package com.iit.gestionstages.service;

import com.iit.gestionstages.entity.PhotoProfil;
import com.iit.gestionstages.entity.Utilisateur;
import com.iit.gestionstages.exception.RegleMetierException;
import com.iit.gestionstages.repository.PhotoProfilRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Iterator;
import java.util.Optional;

/** Photo de l'utilisateur connecté : chacun ne lit et ne modifie que la sienne. */
@Service
@Transactional
public class PhotoService {

    private static final int COTE = 320;
    private static final int DIMENSION_MAX = 6000;
    private static final String FORMAT_REFUSE = "Choisissez une image JPEG ou PNG valide.";

    private final PhotoProfilRepository photoProfilRepository;
    private final SecuriteService securiteService;

    public PhotoService(PhotoProfilRepository photoProfilRepository, SecuriteService securiteService) {
        this.photoProfilRepository = photoProfilRepository;
        this.securiteService = securiteService;
    }

    @Transactional(readOnly = true)
    public Optional<byte[]> lire() {
        return photoProfilRepository.findById(securiteService.courant().getId()).map(PhotoProfil::getDonnees);
    }

    public void enregistrer(byte[] fichier) {
        Utilisateur utilisateur = securiteService.courant();
        byte[] image = carreJpeg(fichier);
        PhotoProfil photo = photoProfilRepository.findById(utilisateur.getId()).orElseGet(() -> {
            PhotoProfil nouvelle = new PhotoProfil();
            nouvelle.setUtilisateur(utilisateur);
            return nouvelle;
        });
        photo.setDonnees(image);
        photo.setMiseAJour(LocalDateTime.now());
        photoProfilRepository.save(photo);
    }

    public void supprimer() {
        photoProfilRepository.deleteById(securiteService.courant().getId());
    }

    /** L'image est toujours réencodée : rien du fichier d'origine (métadonnées, contenu caché) n'est conservé. */
    private byte[] carreJpeg(byte[] fichier) {
        try (ImageInputStream flux = ImageIO.createImageInputStream(new ByteArrayInputStream(fichier))) {
            Iterator<ImageReader> lecteurs = ImageIO.getImageReaders(flux);
            if (!lecteurs.hasNext()) {
                throw new RegleMetierException(FORMAT_REFUSE);
            }
            ImageReader lecteur = lecteurs.next();
            try {
                lecteur.setInput(flux);
                String format = lecteur.getFormatName().toLowerCase();
                if (!format.equals("jpeg") && !format.equals("png")) {
                    throw new RegleMetierException(FORMAT_REFUSE);
                }
                // Les dimensions sont lues avant le décodage, pour refuser une image démesurée.
                if (lecteur.getWidth(0) > DIMENSION_MAX || lecteur.getHeight(0) > DIMENSION_MAX) {
                    throw new RegleMetierException("L'image est trop grande (6000 pixels maximum de côté).");
                }
                return encoder(lecteur.read(0));
            } finally {
                lecteur.dispose();
            }
        } catch (IOException | IndexOutOfBoundsException | IllegalArgumentException ex) {
            throw new RegleMetierException(FORMAT_REFUSE);
        }
    }

    private byte[] encoder(BufferedImage source) throws IOException {
        int cote = Math.min(source.getWidth(), source.getHeight());
        int x = (source.getWidth() - cote) / 2;
        int y = (source.getHeight() - cote) / 2;
        BufferedImage carre = new BufferedImage(COTE, COTE, BufferedImage.TYPE_INT_RGB);
        Graphics2D dessin = carre.createGraphics();
        dessin.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        dessin.setColor(Color.WHITE);
        dessin.fillRect(0, 0, COTE, COTE);
        dessin.drawImage(source, 0, 0, COTE, COTE, x, y, x + cote, y + cote, null);
        dessin.dispose();
        ByteArrayOutputStream sortie = new ByteArrayOutputStream();
        ImageIO.write(carre, "jpg", sortie);
        return sortie.toByteArray();
    }
}

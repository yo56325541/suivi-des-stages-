package com.iit.gestionstages.service;

import com.iit.gestionstages.dto.EtudiantForm;
import com.iit.gestionstages.entity.Etudiant;
import com.iit.gestionstages.entity.Role;
import com.iit.gestionstages.entity.Utilisateur;
import com.iit.gestionstages.exception.IntrouvableException;
import com.iit.gestionstages.exception.RegleMetierException;
import com.iit.gestionstages.repository.EtudiantRepository;
import com.iit.gestionstages.repository.StageRepository;
import com.iit.gestionstages.repository.UtilisateurRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class EtudiantService {

    public static final String MOT_DE_PASSE_INITIAL = "etu123";

    private final EtudiantRepository etudiantRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final StageRepository stageRepository;
    private final PasswordEncoder passwordEncoder;

    public EtudiantService(EtudiantRepository etudiantRepository,
                           UtilisateurRepository utilisateurRepository,
                           StageRepository stageRepository,
                           PasswordEncoder passwordEncoder) {
        this.etudiantRepository = etudiantRepository;
        this.utilisateurRepository = utilisateurRepository;
        this.stageRepository = stageRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<Etudiant> lister() {
        return etudiantRepository.findAllByOrderByNomAscPrenomAsc();
    }

    @Transactional(readOnly = true)
    public List<Etudiant> sansStage() {
        return etudiantRepository.findSansStage();
    }

    @Transactional(readOnly = true)
    public Etudiant trouver(Long id) {
        return etudiantRepository.findById(id)
                .orElseThrow(() -> new IntrouvableException("Étudiant introuvable."));
    }

    public Etudiant creer(EtudiantForm form) {
        String matricule = Textes.propre(form.getMatricule());
        String email = Textes.propre(form.getEmail());
        verifierUnicite(matricule, email, null, null);
        verifierMotDePasse(form.getMotDePasse());

        Utilisateur utilisateur = nouvelUtilisateur(matricule, email, form, Role.ETUDIANT, MOT_DE_PASSE_INITIAL);
        Etudiant etudiant = new Etudiant();
        recopier(etudiant, form, matricule, email);
        etudiant.setUtilisateur(utilisateur);
        return etudiantRepository.save(etudiant);
    }

    public Etudiant modifier(Long id, EtudiantForm form) {
        Etudiant etudiant = trouver(id);
        String matricule = Textes.propre(form.getMatricule());
        String email = Textes.propre(form.getEmail());
        verifierUnicite(matricule, email, etudiant.getId(), etudiant.getUtilisateur().getId());
        verifierMotDePasse(form.getMotDePasse());
        recopier(etudiant, form, matricule, email);
        Utilisateur utilisateur = etudiant.getUtilisateur();
        utilisateur.setUsername(matricule);
        utilisateur.setNom(etudiant.getNom());
        utilisateur.setPrenom(etudiant.getPrenom());
        utilisateur.setEmail(email);
        if (!Textes.vide(form.getMotDePasse())) {
            utilisateur.setPassword(passwordEncoder.encode(form.getMotDePasse().trim()));
        }
        return etudiantRepository.save(etudiant);
    }

    public void supprimer(Long id) {
        Etudiant etudiant = trouver(id);
        if (stageRepository.existsByEtudiantId(id)) {
            throw new RegleMetierException("Impossible de supprimer un étudiant qui a déjà un stage.");
        }
        etudiantRepository.delete(etudiant);
    }

    public boolean motDePasseGenere(EtudiantForm form) {
        return Textes.vide(form.getMotDePasse());
    }

    private void recopier(Etudiant etudiant, EtudiantForm form, String matricule, String email) {
        etudiant.setMatricule(matricule);
        etudiant.setNom(Textes.propre(form.getNom()));
        etudiant.setPrenom(Textes.propre(form.getPrenom()));
        etudiant.setEmail(email);
        etudiant.setFiliere(Textes.propre(form.getFiliere()));
        etudiant.setNiveau(Textes.propre(form.getNiveau()));
        etudiant.setTelephone(Textes.videCommeNul(form.getTelephone()));
    }

    private Utilisateur nouvelUtilisateur(String matricule, String email, EtudiantForm form, Role role, String defaut) {
        Utilisateur utilisateur = new Utilisateur();
        utilisateur.setUsername(matricule);
        utilisateur.setEmail(email);
        utilisateur.setNom(Textes.propre(form.getNom()));
        utilisateur.setPrenom(Textes.propre(form.getPrenom()));
        utilisateur.setRole(role);
        utilisateur.setActif(true);
        String motDePasse = Textes.vide(form.getMotDePasse()) ? defaut : form.getMotDePasse().trim();
        utilisateur.setPassword(passwordEncoder.encode(motDePasse));
        return utilisateur;
    }

    private void verifierUnicite(String matricule, String email, Long etudiantId, Long utilisateurId) {
        boolean matriculePris = etudiantId == null
                ? etudiantRepository.existsByMatricule(matricule)
                : etudiantRepository.existsByMatriculeAndIdNot(matricule, etudiantId);
        if (matriculePris || identifiantPris(matricule, utilisateurId)) {
            throw new RegleMetierException("Ce matricule est déjà utilisé.");
        }
        boolean emailPris = etudiantId == null
                ? etudiantRepository.existsByEmail(email)
                : etudiantRepository.existsByEmailAndIdNot(email, etudiantId);
        if (emailPris || emailPrisAilleurs(email, utilisateurId)) {
            throw new RegleMetierException("Cet e-mail est déjà utilisé.");
        }
    }

    private boolean identifiantPris(String username, Long utilisateurId) {
        return utilisateurRepository.findByUsername(username)
                .filter(utilisateur -> utilisateurId == null || !utilisateur.getId().equals(utilisateurId))
                .isPresent();
    }

    private boolean emailPrisAilleurs(String email, Long utilisateurId) {
        if (utilisateurId == null) {
            return utilisateurRepository.existsByEmail(email);
        }
        return utilisateurRepository.existsByEmailAndIdNot(email, utilisateurId);
    }

    private void verifierMotDePasse(String motDePasse) {
        if (!Textes.vide(motDePasse) && motDePasse.trim().length() < 6) {
            throw new RegleMetierException("Le mot de passe doit contenir au moins 6 caractères.");
        }
    }
}

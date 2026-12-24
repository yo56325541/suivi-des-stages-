package com.iit.gestionstages.service;

import com.iit.gestionstages.dto.EnseignantForm;
import com.iit.gestionstages.entity.Enseignant;
import com.iit.gestionstages.entity.Role;
import com.iit.gestionstages.entity.Utilisateur;
import com.iit.gestionstages.exception.IntrouvableException;
import com.iit.gestionstages.exception.RegleMetierException;
import com.iit.gestionstages.repository.EnseignantRepository;
import com.iit.gestionstages.repository.StageRepository;
import com.iit.gestionstages.repository.UtilisateurRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class EnseignantService {

    public static final String MOT_DE_PASSE_INITIAL = "ens123";

    private final EnseignantRepository enseignantRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final StageRepository stageRepository;
    private final PasswordEncoder passwordEncoder;

    public EnseignantService(EnseignantRepository enseignantRepository,
                             UtilisateurRepository utilisateurRepository,
                             StageRepository stageRepository,
                             PasswordEncoder passwordEncoder) {
        this.enseignantRepository = enseignantRepository;
        this.utilisateurRepository = utilisateurRepository;
        this.stageRepository = stageRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<Enseignant> lister() {
        return enseignantRepository.findAllByOrderByNomAscPrenomAsc();
    }

    @Transactional(readOnly = true)
    public Enseignant trouver(Long id) {
        return enseignantRepository.findById(id)
                .orElseThrow(() -> new IntrouvableException("Enseignant introuvable."));
    }

    public Enseignant creer(EnseignantForm form) {
        String matricule = Textes.propre(form.getMatricule());
        String email = Textes.propre(form.getEmail());
        verifierUnicite(matricule, email, null, null);
        verifierMotDePasse(form.getMotDePasse());

        Utilisateur utilisateur = new Utilisateur();
        utilisateur.setUsername(matricule);
        utilisateur.setEmail(email);
        utilisateur.setNom(Textes.propre(form.getNom()));
        utilisateur.setPrenom(Textes.propre(form.getPrenom()));
        utilisateur.setRole(Role.ENSEIGNANT);
        utilisateur.setActif(true);
        String motDePasse = Textes.vide(form.getMotDePasse()) ? MOT_DE_PASSE_INITIAL : form.getMotDePasse().trim();
        utilisateur.setPassword(passwordEncoder.encode(motDePasse));

        Enseignant enseignant = new Enseignant();
        recopier(enseignant, form, matricule, email);
        enseignant.setUtilisateur(utilisateur);
        return enseignantRepository.save(enseignant);
    }

    public Enseignant modifier(Long id, EnseignantForm form) {
        Enseignant enseignant = trouver(id);
        String matricule = Textes.propre(form.getMatricule());
        String email = Textes.propre(form.getEmail());
        verifierUnicite(matricule, email, enseignant.getId(), enseignant.getUtilisateur().getId());
        verifierMotDePasse(form.getMotDePasse());
        recopier(enseignant, form, matricule, email);
        Utilisateur utilisateur = enseignant.getUtilisateur();
        utilisateur.setUsername(matricule);
        utilisateur.setNom(enseignant.getNom());
        utilisateur.setPrenom(enseignant.getPrenom());
        utilisateur.setEmail(email);
        if (!Textes.vide(form.getMotDePasse())) {
            utilisateur.setPassword(passwordEncoder.encode(form.getMotDePasse().trim()));
        }
        return enseignantRepository.save(enseignant);
    }

    public void supprimer(Long id) {
        if (stageRepository.existsByEnseignantId(id)) {
            throw new RegleMetierException("Réaffectez d'abord les stages de cet enseignant avant de le supprimer.");
        }
        enseignantRepository.delete(trouver(id));
    }

    private void recopier(Enseignant enseignant, EnseignantForm form, String matricule, String email) {
        enseignant.setMatricule(matricule);
        enseignant.setNom(Textes.propre(form.getNom()));
        enseignant.setPrenom(Textes.propre(form.getPrenom()));
        enseignant.setEmail(email);
        enseignant.setSpecialite(Textes.propre(form.getSpecialite()));
        enseignant.setGrade(Textes.propre(form.getGrade()));
        enseignant.setTelephone(Textes.videCommeNul(form.getTelephone()));
    }

    private void verifierUnicite(String matricule, String email, Long enseignantId, Long utilisateurId) {
        boolean matriculePris = enseignantId == null
                ? enseignantRepository.existsByMatricule(matricule)
                : enseignantRepository.existsByMatriculeAndIdNot(matricule, enseignantId);
        if (matriculePris || identifiantPris(matricule, utilisateurId)) {
            throw new RegleMetierException("Ce matricule est déjà utilisé.");
        }
        boolean emailPris = enseignantId == null
                ? enseignantRepository.existsByEmail(email)
                : enseignantRepository.existsByEmailAndIdNot(email, enseignantId);
        if (emailPris || (utilisateurId == null
                ? utilisateurRepository.existsByEmail(email)
                : utilisateurRepository.existsByEmailAndIdNot(email, utilisateurId))) {
            throw new RegleMetierException("Cet e-mail est déjà utilisé.");
        }
    }

    private boolean identifiantPris(String username, Long utilisateurId) {
        return utilisateurRepository.findByUsername(username)
                .filter(utilisateur -> utilisateurId == null || !utilisateur.getId().equals(utilisateurId))
                .isPresent();
    }

    private void verifierMotDePasse(String motDePasse) {
        if (!Textes.vide(motDePasse) && motDePasse.trim().length() < 6) {
            throw new RegleMetierException("Le mot de passe doit contenir au moins 6 caractères.");
        }
    }
}

package com.iit.gestionstages.service;

import com.iit.gestionstages.dto.MotDePasseForm;
import com.iit.gestionstages.entity.Utilisateur;
import com.iit.gestionstages.exception.RegleMetierException;
import com.iit.gestionstages.repository.UtilisateurRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ProfilService {

    private final SecuriteService securiteService;
    private final UtilisateurRepository utilisateurRepository;
    private final PasswordEncoder passwordEncoder;

    public ProfilService(SecuriteService securiteService, UtilisateurRepository utilisateurRepository,
                         PasswordEncoder passwordEncoder) {
        this.securiteService = securiteService;
        this.utilisateurRepository = utilisateurRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /** Change le mot de passe de l'utilisateur connecté, et de lui seul. */
    public void changerMotDePasse(MotDePasseForm form) {
        Utilisateur utilisateur = securiteService.courant();
        if (!passwordEncoder.matches(form.getActuel(), utilisateur.getPassword())) {
            throw new RegleMetierException("Le mot de passe actuel est incorrect.");
        }
        if (!form.getNouveau().equals(form.getConfirmation())) {
            throw new RegleMetierException("La confirmation ne correspond pas au nouveau mot de passe.");
        }
        utilisateur.setPassword(passwordEncoder.encode(form.getNouveau()));
        utilisateurRepository.save(utilisateur);
    }
}

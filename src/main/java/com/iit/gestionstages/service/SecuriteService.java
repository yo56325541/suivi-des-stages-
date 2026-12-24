package com.iit.gestionstages.service;

import com.iit.gestionstages.entity.Enseignant;
import com.iit.gestionstages.entity.Etudiant;
import com.iit.gestionstages.entity.Role;
import com.iit.gestionstages.entity.Utilisateur;
import com.iit.gestionstages.exception.AccesRefuseException;
import com.iit.gestionstages.repository.EnseignantRepository;
import com.iit.gestionstages.repository.EtudiantRepository;
import com.iit.gestionstages.repository.UtilisateurRepository;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
public class SecuriteService {

    private final UtilisateurRepository utilisateurRepository;
    private final EtudiantRepository etudiantRepository;
    private final EnseignantRepository enseignantRepository;

    public SecuriteService(UtilisateurRepository utilisateurRepository,
                           EtudiantRepository etudiantRepository,
                           EnseignantRepository enseignantRepository) {
        this.utilisateurRepository = utilisateurRepository;
        this.etudiantRepository = etudiantRepository;
        this.enseignantRepository = enseignantRepository;
    }

    public Utilisateur courant() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() || authentication instanceof AnonymousAuthenticationToken) {
            throw new AccesRefuseException("Authentification requise.");
        }
        return utilisateurRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new AccesRefuseException("Session invalide : utilisateur introuvable."));
    }

    public boolean estAdmin() {
        return courant().getRole() == Role.ADMIN;
    }

    public Etudiant etudiantCourant() {
        Utilisateur utilisateur = courant();
        if (utilisateur.getRole() != Role.ETUDIANT) {
            throw new AccesRefuseException("Cette action est réservée à l'étudiant stagiaire.");
        }
        return etudiantRepository.findByUtilisateurUsername(utilisateur.getUsername())
                .orElseThrow(() -> new AccesRefuseException("Profil étudiant introuvable."));
    }

    public Enseignant enseignantCourant() {
        Utilisateur utilisateur = courant();
        if (utilisateur.getRole() != Role.ENSEIGNANT) {
            throw new AccesRefuseException("Cette action est réservée à l'enseignant encadrant.");
        }
        return enseignantRepository.findByUtilisateurUsername(utilisateur.getUsername())
                .orElseThrow(() -> new AccesRefuseException("Profil enseignant introuvable."));
    }
}

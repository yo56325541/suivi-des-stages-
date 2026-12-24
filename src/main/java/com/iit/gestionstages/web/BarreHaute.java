package com.iit.gestionstages.web;

import com.iit.gestionstages.entity.Utilisateur;
import com.iit.gestionstages.repository.PhotoProfilRepository;
import com.iit.gestionstages.repository.UtilisateurRepository;
import com.iit.gestionstages.service.NotificationService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Données communes à toutes les pages, lues par le layout via {@code @barre}.
 * Contrairement à un @ModelAttribute, elles restent disponibles sur les pages d'erreur.
 */
@Component("barre")
public class BarreHaute {

    private static final int NOTIFICATIONS_AFFICHEES = 6;

    private final UtilisateurRepository utilisateurRepository;
    private final PhotoProfilRepository photoProfilRepository;
    private final NotificationService notificationService;
    private final HttpServletRequest requete;

    public BarreHaute(UtilisateurRepository utilisateurRepository, PhotoProfilRepository photoProfilRepository,
                      NotificationService notificationService, HttpServletRequest requete) {
        this.utilisateurRepository = utilisateurRepository;
        this.photoProfilRepository = photoProfilRepository;
        this.notificationService = notificationService;
        this.requete = requete;
    }

    public record Donnees(String chemin, String nom, String role, String initiales, String photo,
                          List<NotificationService.NotificationVue> notifications, long nonLues) {
    }

    public Donnees charger() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String chemin = requete.getRequestURI().substring(requete.getContextPath().length());
        return Optional.ofNullable(authentication)
                .flatMap(auth -> utilisateurRepository.findByUsername(auth.getName()))
                .map(utilisateur -> donnees(chemin, utilisateur))
                .orElseGet(() -> new Donnees(chemin, "", "", "", null, List.of(), 0));
    }

    private Donnees donnees(String chemin, Utilisateur utilisateur) {
        String photo = photoProfilRepository.dateMiseAJour(utilisateur.getId())
                .map(date -> "/profil/photo?v=" + date.toInstant(ZoneOffset.UTC).toEpochMilli()).orElse(null);
        return new Donnees(chemin, utilisateur.getNomComplet(), utilisateur.getRole().getLibelle(),
                (initiale(utilisateur.getPrenom()) + initiale(utilisateur.getNom())).toUpperCase(Locale.FRENCH), photo,
                notificationService.dernieres(utilisateur, NOTIFICATIONS_AFFICHEES),
                notificationService.nonLues(utilisateur));
    }

    private String initiale(String valeur) {
        return valeur == null || valeur.isBlank() ? "" : valeur.substring(0, 1);
    }
}

package com.iit.gestionstages.service;

import com.iit.gestionstages.entity.Avancement;
import com.iit.gestionstages.entity.Enseignant;
import com.iit.gestionstages.entity.EtapeStage;
import com.iit.gestionstages.entity.Livrable;
import com.iit.gestionstages.entity.Notification;
import com.iit.gestionstages.entity.Observation;
import com.iit.gestionstages.entity.ReunionSuivi;
import com.iit.gestionstages.entity.Role;
import com.iit.gestionstages.entity.Stage;
import com.iit.gestionstages.entity.StatutEtape;
import com.iit.gestionstages.entity.Utilisateur;
import com.iit.gestionstages.repository.NotificationRepository;
import com.iit.gestionstages.repository.UtilisateurRepository;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/** Prévient chaque personne concernée par un événement de stage, sauf celle qui en est l'auteur. */
@Service
@Transactional
public class NotificationService {

    private static final String ETAPE_A_VALIDER = "Étape à valider : ";
    static final String ETAPE_VALIDEE = "Étape validée";
    static final String ETAPE_A_REPRENDRE = "Étape à reprendre";

    private final NotificationRepository notificationRepository;
    private final UtilisateurRepository utilisateurRepository;

    public NotificationService(NotificationRepository notificationRepository, UtilisateurRepository utilisateurRepository) {
        this.notificationRepository = notificationRepository;
        this.utilisateurRepository = utilisateurRepository;
    }

    public record NotificationVue(String type, String titre, String detail, String quand, String url, boolean lue) {
    }

    @Transactional(readOnly = true)
    public List<NotificationVue> dernieres(Utilisateur utilisateur, int nombre) {
        LocalDateTime maintenant = LocalDateTime.now();
        return notificationRepository
                .findByDestinataireUsernameOrderByDateCreationDescIdDesc(utilisateur.getUsername(), Limit.of(nombre)).stream()
                .map(n -> new NotificationVue(n.getType(), n.getTitre(), n.getDetail(),
                        TableauBordService.quand(n.getDateCreation(), maintenant),
                        lien(utilisateur.getRole(), n.getType(), n.getTitre(), n.getStage().getId()), n.isLue()))
                .toList();
    }

    @Transactional(readOnly = true)
    public long nonLues(Utilisateur utilisateur) {
        return notificationRepository.countByDestinataireUsernameAndLueFalse(utilisateur.getUsername());
    }

    public void marquerLues(Utilisateur utilisateur) {
        notificationRepository.marquerLues(utilisateur.getId());
    }

    public void oublierStage(Long stageId) {
        notificationRepository.deleteByStageId(stageId);
    }

    public void reunion(ReunionSuivi reunion, LocalDateTime date) {
        Stage stage = reunion.getStage();
        String detail = reunion.getEnseignant().getNomComplet() + " · " + reunion.getObjet();
        etudiant(stage, "reunion", "Réunion de suivi", detail, date);
        administrateurs(stage, "reunion", "Réunion avec " + stage.getEtudiant().getNomComplet(), detail, date);
    }

    public void observation(Observation observation, LocalDateTime date) {
        Stage stage = observation.getStage();
        String auteur = "par " + observation.getEnseignant().getNomComplet();
        etudiant(stage, "observation", "Nouvelle observation", auteur, date);
        administrateurs(stage, "observation", "Nouvelle observation",
                auteur + " pour " + stage.getEtudiant().getNomComplet(), date);
    }

    public void livrable(Livrable livrable, LocalDateTime date) {
        String detail = livrable.getEtudiant().getNomComplet() + " · " + livrable.getTitre();
        encadrant(livrable.getStage(), "livrable", "Livrable déposé", detail, date);
        administrateurs(livrable.getStage(), "livrable", "Livrable déposé", detail, date);
    }

    public void avancement(Avancement avancement, LocalDateTime date) {
        String titre = avancement.isSoumis() && avancement.getEtape() != null
                ? ETAPE_A_VALIDER + avancement.getEtape().getLibelle()
                : "Avancement déclaré : " + avancement.getPourcentage() + " %";
        String detail = "par " + avancement.getEtudiant().getNomComplet();
        encadrant(avancement.getStage(), "avancement", titre, detail, date);
        administrateurs(avancement.getStage(), "avancement", titre, detail, date);
    }

    public void decision(EtapeStage etape) {
        String titre = etape.getStatut() == StatutEtape.VALIDEE ? ETAPE_VALIDEE : ETAPE_A_REPRENDRE;
        etudiant(etape.getStage(), "stage", titre, etape.getLibelle(), LocalDateTime.now());
    }

    public void stageValide(Stage stage) {
        etudiant(stage, "stage", "Stage validé", stage.getSujet(), LocalDateTime.now());
        administrateurs(stage, "stage", "Stage validé", stage.getEtudiant().getNomComplet(), LocalDateTime.now());
    }

    public void stageOuvert(Stage stage) {
        etudiant(stage, "stage", "Votre stage est ouvert", stage.getSujet(), LocalDateTime.now());
        encadrant(stage, "stage", "Nouvel étudiant à encadrer", stage.getEtudiant().getNomComplet(), LocalDateTime.now());
    }

    public void encadrantModifie(Stage stage) {
        Enseignant enseignant = stage.getEnseignant();
        etudiant(stage, "stage", "Encadrant modifié",
                enseignant == null ? "Non affecté pour le moment" : enseignant.getNomComplet(), LocalDateTime.now());
        encadrant(stage, "stage", "Nouvel étudiant à encadrer", stage.getEtudiant().getNomComplet(), LocalDateTime.now());
    }

    /** Page, et bloc de la page, qui montre l'événement annoncé. */
    static String lien(Role role, String type, String titre, Long stageId) {
        String dossier = urlStage(role, stageId);
        boolean etape = titre.startsWith(ETAPE_A_VALIDER) || titre.equals(ETAPE_VALIDEE) || titre.equals(ETAPE_A_REPRENDRE);
        return switch (type) {
            case "reunion" -> "/reunions";
            case "observation" -> "/observations";
            case "livrable" -> dossier + "#livrables";
            case "avancement" -> dossier + (etape ? "#etapes" : "#avancements");
            default -> etape ? dossier + "#etapes" : dossier;
        };
    }

    public static String urlStage(Role role, Long stageId) {
        return switch (role) {
            case ADMIN -> "/admin/stages/" + stageId;
            case ENSEIGNANT -> "/enseignant/stages/" + stageId;
            case ETUDIANT -> "/etudiant";
        };
    }

    private void etudiant(Stage stage, String type, String titre, String detail, LocalDateTime date) {
        creer(stage.getEtudiant().getUtilisateur(), stage, type, titre, detail, date);
    }

    private void encadrant(Stage stage, String type, String titre, String detail, LocalDateTime date) {
        if (stage.getEnseignant() != null) {
            creer(stage.getEnseignant().getUtilisateur(), stage, type, titre, detail, date);
        }
    }

    private void administrateurs(Stage stage, String type, String titre, String detail, LocalDateTime date) {
        utilisateurRepository.findByRoleAndActifTrue(Role.ADMIN)
                .forEach(admin -> creer(admin, stage, type, titre, detail, date));
    }

    private void creer(Utilisateur destinataire, Stage stage, String type, String titre, String detail, LocalDateTime date) {
        notificationRepository.save(new Notification(destinataire, stage, type, titre, detail, date));
    }
}

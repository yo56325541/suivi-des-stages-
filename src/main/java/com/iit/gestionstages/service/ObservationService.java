package com.iit.gestionstages.service;

import com.iit.gestionstages.entity.EtapeStage;
import com.iit.gestionstages.entity.Observation;
import com.iit.gestionstages.entity.Stage;
import com.iit.gestionstages.entity.Utilisateur;
import com.iit.gestionstages.repository.EtapeStageRepository;
import com.iit.gestionstages.repository.NotificationRepository;
import com.iit.gestionstages.repository.ObservationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/** Observations et commentaires d'étape visibles par la personne connectée, du plus récent au plus ancien. */
@Service
@Transactional(readOnly = true)
public class ObservationService {

    private final ObservationRepository observationRepository;
    private final EtapeStageRepository etapeStageRepository;
    private final NotificationRepository notificationRepository;
    private final SecuriteService securiteService;

    public ObservationService(ObservationRepository observationRepository,
                              EtapeStageRepository etapeStageRepository,
                              NotificationRepository notificationRepository,
                              SecuriteService securiteService) {
        this.observationRepository = observationRepository;
        this.etapeStageRepository = etapeStageRepository;
        this.notificationRepository = notificationRepository;
        this.securiteService = securiteService;
    }

    /** {@code date} est nulle quand elle n'a pas été enregistrée ; {@code heure} est fausse si seul le jour est connu. */
    public record ObservationVue(Long stageId, String etudiant, String auteur, String etape,
                                 String contenu, String recommandation, LocalDateTime date, boolean heure) {
    }

    public List<ObservationVue> visibles() {
        Utilisateur utilisateur = securiteService.courant();
        List<Observation> observations;
        List<EtapeStage> etapes;
        switch (utilisateur.getRole()) {
            case ADMIN -> {
                observations = observationRepository.findAll();
                etapes = etapeStageRepository.findByCommentaireValidationIsNotNull();
            }
            case ENSEIGNANT -> {
                Long id = securiteService.enseignantCourant().getId();
                observations = observationRepository.findByStageEnseignantId(id);
                etapes = etapeStageRepository.findByCommentaireValidationIsNotNullAndStageEnseignantId(id);
            }
            default -> {
                Long id = securiteService.etudiantCourant().getId();
                observations = observationRepository.findByStageEtudiantId(id);
                etapes = etapeStageRepository.findByCommentaireValidationIsNotNullAndStageEtudiantId(id);
            }
        }
        List<ObservationVue> vues = new ArrayList<>(observations.stream().map(this::vue).toList());
        // Les commentaires plus anciens que l'enregistrement en observation n'existent que sur l'étape.
        etapes.stream()
                .filter(etape -> observations.stream().noneMatch(o -> o.getEtape() != null
                        && o.getEtape().getId().equals(etape.getId())
                        && Objects.equals(o.getContenu(), etape.getCommentaireValidation())))
                .map(this::vue)
                .forEach(vues::add);
        vues.sort(Comparator.comparing(ObservationVue::date, Comparator.nullsFirst(Comparator.naturalOrder())).reversed());
        return vues;
    }

    private ObservationVue vue(Observation o) {
        return new ObservationVue(o.getStage().getId(), o.getStage().getEtudiant().getNomComplet(),
                o.getEnseignant().getNomComplet(), o.getEtape() == null ? null : o.getEtape().getLibelle(),
                o.getContenu(), o.getRecommandation(), o.getDateCreation(), true);
    }

    private ObservationVue vue(EtapeStage etape) {
        Stage stage = etape.getStage();
        // L'heure exacte de la décision n'est gardée que dans la notification envoyée à l'étudiant.
        LocalDateTime heure = notificationRepository
                .findFirstByStageIdAndTitreInAndDetailOrderByDateCreationDesc(stage.getId(),
                        List.of(NotificationService.ETAPE_VALIDEE, NotificationService.ETAPE_A_REPRENDRE), etape.getLibelle())
                .map(n -> n.getDateCreation())
                .orElse(null);
        LocalDateTime jour = etape.getDateValidation() == null ? null : etape.getDateValidation().atStartOfDay();
        return new ObservationVue(stage.getId(), stage.getEtudiant().getNomComplet(),
                stage.getEnseignant() == null ? null : stage.getEnseignant().getNomComplet(), etape.getLibelle(),
                etape.getCommentaireValidation(), null, heure != null ? heure : jour, heure != null);
    }
}

package com.iit.gestionstages.service;

import com.iit.gestionstages.dto.AvancementForm;
import com.iit.gestionstages.dto.DecisionEtapeForm;
import com.iit.gestionstages.dto.LivrableForm;
import com.iit.gestionstages.dto.ObservationForm;
import com.iit.gestionstages.dto.ReunionForm;
import com.iit.gestionstages.entity.Avancement;
import com.iit.gestionstages.entity.Enseignant;
import com.iit.gestionstages.entity.EtapeStage;
import com.iit.gestionstages.entity.Etudiant;
import com.iit.gestionstages.entity.Livrable;
import com.iit.gestionstages.entity.Observation;
import com.iit.gestionstages.entity.ReunionSuivi;
import com.iit.gestionstages.entity.Stage;
import com.iit.gestionstages.entity.StatutEtape;
import com.iit.gestionstages.entity.StatutStage;
import com.iit.gestionstages.exception.AccesRefuseException;
import com.iit.gestionstages.exception.IntrouvableException;
import com.iit.gestionstages.exception.RegleMetierException;
import com.iit.gestionstages.repository.EtapeStageRepository;
import com.iit.gestionstages.repository.ObservationRepository;
import com.iit.gestionstages.repository.StageRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Service
@Transactional
public class SuiviService {

    private final StageRepository stageRepository;
    private final EtapeStageRepository etapeStageRepository;
    private final ObservationRepository observationRepository;
    private final SecuriteService securiteService;
    private final NotificationService notificationService;

    public SuiviService(StageRepository stageRepository,
                        EtapeStageRepository etapeStageRepository,
                        ObservationRepository observationRepository,
                        SecuriteService securiteService,
                        NotificationService notificationService) {
        this.stageRepository = stageRepository;
        this.etapeStageRepository = etapeStageRepository;
        this.observationRepository = observationRepository;
        this.securiteService = securiteService;
        this.notificationService = notificationService;
    }

    public ReunionSuivi planifier(Long stageId, ReunionForm form) {
        Stage stage = stageOuvert(stageId);
        Enseignant enseignant = verifierEncadrant(stage);
        return enregistrerReunion(stage, enseignant, form);
    }

    public ReunionSuivi enregistrerReunion(Stage stage, Enseignant enseignant, ReunionForm form) {
        ReunionSuivi reunion = new ReunionSuivi();
        reunion.setStage(stage);
        reunion.setEnseignant(enseignant);
        reunion.setDateReunion(form.getDateReunion());
        reunion.setLieu(Textes.propre(form.getLieu()));
        reunion.setObjet(Textes.propre(form.getObjet()));
        reunion.setCompteRendu(Textes.videCommeNul(form.getCompteRendu()));
        stage.getReunions().add(reunion);
        stageRepository.save(stage);
        notificationService.reunion(reunion, LocalDateTime.now());
        return reunion;
    }

    public Observation commenter(Long stageId, ObservationForm form) {
        Stage stage = stageOuvert(stageId);
        Enseignant enseignant = verifierEncadrant(stage);
        return enregistrerObservation(stage, enseignant, form);
    }

    public Observation enregistrerObservation(Stage stage, Enseignant enseignant, ObservationForm form) {
        Observation observation = new Observation();
        observation.setStage(stage);
        observation.setEnseignant(enseignant);
        observation.setContenu(Textes.propre(form.getContenu()));
        observation.setRecommandation(Textes.videCommeNul(form.getRecommandation()));
        observation.setEtape(etapeDuStage(stage, form.getEtapeId()));
        stage.getObservations().add(observation);
        stageRepository.save(stage);
        notificationService.observation(observation, LocalDateTime.now());
        return observation;
    }

    public EtapeStage decider(Long etapeId, DecisionEtapeForm form) {
        EtapeStage etape = etapeStageRepository.findById(etapeId)
                .orElseThrow(() -> new IntrouvableException("Étape introuvable."));
        Stage stage = etape.getStage();
        Enseignant enseignant = verifierEncadrant(stage);
        if (stage.getStatut() == StatutStage.VALIDE) {
            throw new RegleMetierException("Le stage est déjà validé.");
        }
        if (form.getStatut() != StatutEtape.VALIDEE && form.getStatut() != StatutEtape.A_REPRENDRE) {
            throw new RegleMetierException("La décision doit valider l'étape ou demander une reprise.");
        }
        etape.setStatut(form.getStatut());
        etape.setCommentaireValidation(Textes.videCommeNul(form.getCommentaire()));
        etape.setDateValidation(form.getStatut() == StatutEtape.VALIDEE ? LocalDate.now() : null);
        if (etape.getCommentaireValidation() != null) {
            // Gardé aussi en observation : l'étudiant le lit et une nouvelle décision ne l'efface pas.
            Observation observation = new Observation();
            observation.setStage(stage);
            observation.setEnseignant(enseignant);
            observation.setEtape(etape);
            observation.setContenu(etape.getCommentaireValidation());
            stage.getObservations().add(observation);
        }
        notificationService.decision(etape);
        return etapeStageRepository.save(etape);
    }

    public Stage cloturer(Long stageId) {
        Stage stage = trouver(stageId);
        verifierEncadrant(stage);
        boolean toutesValidees = !stage.getEtapes().isEmpty()
                && stage.getEtapes().stream().allMatch(etape -> etape.getStatut() == StatutEtape.VALIDEE);
        if (!toutesValidees) {
            throw new RegleMetierException("Toutes les étapes doivent être validées avant de valider le stage.");
        }
        stage.setStatut(StatutStage.VALIDE);
        notificationService.stageValide(stage);
        return stageRepository.save(stage);
    }

    public Avancement declarerAvancement(AvancementForm form) {
        Etudiant etudiant = securiteService.etudiantCourant();
        Stage stage = stageRepository.findByEtudiantId(etudiant.getId())
                .orElseThrow(() -> new RegleMetierException("Aucun stage ne vous est affecté."));
        exigerStageOuvert(stage);
        Avancement avancement = new Avancement();
        avancement.setStage(stage);
        avancement.setEtudiant(etudiant);
        avancement.setPourcentage(form.getPourcentage());
        avancement.setDescription(Textes.propre(form.getDescription()));
        avancement.setSoumis(form.isSoumettre());
        EtapeStage etape = etapeDuStage(stage, form.getEtapeId());
        avancement.setEtape(etape);
        if (etape != null) {
            if (etape.getStatut() == StatutEtape.VALIDEE) {
                throw new RegleMetierException("Cette étape est déjà validée.");
            }
            etape.setStatut(form.isSoumettre() ? StatutEtape.SOUMISE : StatutEtape.EN_COURS);
        }
        stage.getAvancements().add(avancement);
        stageRepository.save(stage);
        notificationService.avancement(avancement, LocalDateTime.now());
        return avancement;
    }

    public Livrable deposerLivrable(LivrableForm form) {
        Etudiant etudiant = securiteService.etudiantCourant();
        Stage stage = stageRepository.findByEtudiantId(etudiant.getId())
                .orElseThrow(() -> new RegleMetierException("Aucun stage ne vous est affecté."));
        exigerStageOuvert(stage);
        Livrable livrable = new Livrable();
        livrable.setStage(stage);
        livrable.setEtudiant(etudiant);
        livrable.setTitre(Textes.propre(form.getTitre()));
        livrable.setDescription(Textes.videCommeNul(form.getDescription()));
        livrable.setLien(Textes.propre(form.getLien()));
        EtapeStage etape = etapeDuStage(stage, form.getEtapeId());
        if (etape != null && etape.getStatut() == StatutEtape.VALIDEE) {
            throw new RegleMetierException("Cette étape est déjà validée.");
        }
        livrable.setEtape(etape);
        stage.getLivrables().add(livrable);
        stageRepository.save(stage);
        notificationService.livrable(livrable, LocalDateTime.now());
        return livrable;
    }

    @Transactional(readOnly = true)
    public EtapeStage trouverEtape(Long id) {
        return etapeStageRepository.findById(id)
                .orElseThrow(() -> new IntrouvableException("Étape introuvable."));
    }

    public Stage trouverPourEncadrant(Long stageId) {
        Stage stage = trouver(stageId);
        verifierEncadrant(stage);
        return stage;
    }

    public Stage trouverPourEtudiantCourant() {
        Etudiant etudiant = securiteService.etudiantCourant();
        return stageRepository.findByEtudiantId(etudiant.getId()).orElse(null);
    }

    private Stage stageOuvert(Long stageId) {
        Stage stage = trouver(stageId);
        if (stage.getStatut() == StatutStage.VALIDE) {
            throw new RegleMetierException("Le stage est déjà validé.");
        }
        return stage;
    }

    private void exigerStageOuvert(Stage stage) {
        if (!stage.isModifiableParEtudiant()) {
            throw new RegleMetierException("Le stage n'est pas en cours : les dépôts sont suspendus.");
        }
    }

    private Stage trouver(Long id) {
        return stageRepository.findById(id).orElseThrow(() -> new IntrouvableException("Stage introuvable."));
    }

    private Enseignant verifierEncadrant(Stage stage) {
        Enseignant enseignant = securiteService.enseignantCourant();
        if (stage.getEnseignant() == null || !stage.getEnseignant().getId().equals(enseignant.getId())) {
            throw new AccesRefuseException("Ce stage ne vous est pas affecté.");
        }
        return enseignant;
    }

    private EtapeStage etapeDuStage(Stage stage, Long etapeId) {
        if (etapeId == null) {
            return null;
        }
        return stage.getEtapes().stream()
                .filter(etape -> etape.getId().equals(etapeId))
                .findFirst()
                .orElseThrow(() -> new RegleMetierException("Cette étape n'appartient pas au stage."));
    }
}

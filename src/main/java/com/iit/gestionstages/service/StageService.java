package com.iit.gestionstages.service;

import com.iit.gestionstages.dto.StageForm;
import com.iit.gestionstages.entity.Enseignant;
import com.iit.gestionstages.entity.Entreprise;
import com.iit.gestionstages.entity.EtapeStage;
import com.iit.gestionstages.entity.Etudiant;
import com.iit.gestionstages.entity.Role;
import com.iit.gestionstages.entity.Stage;
import com.iit.gestionstages.entity.StatutStage;
import com.iit.gestionstages.entity.Utilisateur;
import com.iit.gestionstages.exception.AccesRefuseException;
import com.iit.gestionstages.exception.IntrouvableException;
import com.iit.gestionstages.exception.RegleMetierException;
import com.iit.gestionstages.repository.EnseignantRepository;
import com.iit.gestionstages.repository.EntrepriseRepository;
import com.iit.gestionstages.repository.EtudiantRepository;
import com.iit.gestionstages.repository.StageRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

@Service
@Transactional
public class StageService {

    private final StageRepository stageRepository;
    private final EtudiantRepository etudiantRepository;
    private final EnseignantRepository enseignantRepository;
    private final EntrepriseRepository entrepriseRepository;
    private final SecuriteService securiteService;
    private final NotificationService notificationService;

    public StageService(StageRepository stageRepository,
                        EtudiantRepository etudiantRepository,
                        EnseignantRepository enseignantRepository,
                        EntrepriseRepository entrepriseRepository,
                        SecuriteService securiteService,
                        NotificationService notificationService) {
        this.stageRepository = stageRepository;
        this.etudiantRepository = etudiantRepository;
        this.enseignantRepository = enseignantRepository;
        this.entrepriseRepository = entrepriseRepository;
        this.securiteService = securiteService;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public List<Stage> lister() {
        return stageRepository.findAllByOrderByDateDebutDesc();
    }

    @Transactional(readOnly = true)
    public List<Stage> listerParEnseignant(Long enseignantId) {
        return stageRepository.findByEnseignantIdOrderByDateDebutDesc(enseignantId);
    }

    @Transactional(readOnly = true)
    public Stage trouver(Long id) {
        return stageRepository.findById(id).orElseThrow(() -> new IntrouvableException("Stage introuvable."));
    }

    @Transactional(readOnly = true)
    public Stage trouverVisible(Long id) {
        Stage stage = trouver(id);
        Utilisateur utilisateur = securiteService.courant();
        if (utilisateur.getRole() == Role.ADMIN) {
            return stage;
        }
        if (utilisateur.getRole() == Role.ENSEIGNANT) {
            Enseignant enseignant = securiteService.enseignantCourant();
            if (stage.getEnseignant() == null || !stage.getEnseignant().getId().equals(enseignant.getId())) {
                throw new AccesRefuseException("Ce stage ne vous est pas affecté.");
            }
            return stage;
        }
        Etudiant etudiant = securiteService.etudiantCourant();
        if (!stage.getEtudiant().getId().equals(etudiant.getId())) {
            throw new AccesRefuseException("Ce stage ne vous appartient pas.");
        }
        return stage;
    }

    @Transactional(readOnly = true)
    public Stage stageDeLEtudiant(Long etudiantId) {
        return stageRepository.findByEtudiantId(etudiantId).orElse(null);
    }

    public Stage creer(StageForm form) {
        Etudiant etudiant = etudiantRepository.findById(form.getEtudiantId())
                .orElseThrow(() -> new IntrouvableException("Étudiant introuvable."));
        if (stageRepository.existsByEtudiantId(etudiant.getId())) {
            throw new RegleMetierException("Cet étudiant a déjà un stage.");
        }
        Stage stage = new Stage();
        stage.setEtudiant(etudiant);
        appliquer(stage, form, true);
        ajouterEtapesStandard(stage);
        Stage enregistre = stageRepository.saveAndFlush(stage);
        etudiant.setStage(enregistre);
        notificationService.stageOuvert(enregistre);
        return enregistre;
    }

    public Stage modifier(Long id, StageForm form) {
        Stage stage = trouver(id);
        if (!stage.getEtudiant().getId().equals(form.getEtudiantId())) {
            throw new RegleMetierException("L'étudiant d'un stage existant ne peut pas être remplacé.");
        }
        Enseignant ancien = stage.getEnseignant();
        appliquer(stage, form, false);
        if (!Objects.equals(ancien == null ? null : ancien.getId(), form.getEnseignantId())) {
            notificationService.encadrantModifie(stage);
        }
        return stageRepository.save(stage);
    }

    public void supprimer(Long id) {
        Stage stage = trouver(id);
        notificationService.oublierStage(id);
        stage.getObservations().forEach(observation -> observation.setEtape(null));
        stage.getLivrables().forEach(livrable -> livrable.setEtape(null));
        stage.getAvancements().forEach(avancement -> avancement.setEtape(null));
        stageRepository.saveAndFlush(stage);
        if (stage.getEtudiant() != null) {
            stage.getEtudiant().setStage(null);
        }
        stageRepository.delete(stage);
    }

    private void appliquer(Stage stage, StageForm form, boolean creation) {
        if (form.getDateFin().isBefore(form.getDateDebut())) {
            throw new RegleMetierException("La date de fin doit être postérieure à la date de début.");
        }
        Entreprise entreprise = entrepriseRepository.findById(form.getEntrepriseId())
                .orElseThrow(() -> new IntrouvableException("Entreprise introuvable."));
        Enseignant enseignant = null;
        if (form.getEnseignantId() != null) {
            enseignant = enseignantRepository.findById(form.getEnseignantId())
                    .orElseThrow(() -> new IntrouvableException("Enseignant introuvable."));
        }
        stage.setSujet(Textes.propre(form.getSujet()));
        stage.setDescription(Textes.videCommeNul(form.getDescription()));
        stage.setDateDebut(form.getDateDebut());
        stage.setDateFin(form.getDateFin());
        stage.setEntreprise(entreprise);
        stage.setEnseignant(enseignant);
        if (form.getStatut() != null) {
            stage.setStatut(form.getStatut());
        } else if (creation) {
            stage.setStatut(enseignant == null ? StatutStage.PLANIFIE : StatutStage.EN_COURS);
        }
    }

    private void ajouterEtapesStandard(Stage stage) {
        stage.ajouterEtape(etape(1, "Cadrage", "Prise de contact, compréhension du sujet et planification du stage."));
        stage.ajouterEtape(etape(2, "Conception", "Analyse du besoin et conception de la solution."));
        stage.ajouterEtape(etape(3, "Réalisation", "Mise en œuvre des travaux confiés par l'entreprise."));
        stage.ajouterEtape(etape(4, "Rapport", "Rédaction du rapport de stage."));
        stage.ajouterEtape(etape(5, "Soutenance", "Préparation et passage de la soutenance."));
    }

    private EtapeStage etape(int ordre, String libelle, String description) {
        EtapeStage etape = new EtapeStage();
        etape.setOrdre(ordre);
        etape.setLibelle(libelle);
        etape.setDescription(description);
        etape.setStatut(com.iit.gestionstages.entity.StatutEtape.A_FAIRE);
        return etape;
    }
}

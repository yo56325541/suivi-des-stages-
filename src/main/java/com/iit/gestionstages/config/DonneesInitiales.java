package com.iit.gestionstages.config;

import com.iit.gestionstages.dto.EnseignantForm;
import com.iit.gestionstages.dto.EntrepriseForm;
import com.iit.gestionstages.dto.EtudiantForm;
import com.iit.gestionstages.dto.ObservationForm;
import com.iit.gestionstages.dto.ReunionForm;
import com.iit.gestionstages.dto.StageForm;
import com.iit.gestionstages.entity.EtapeStage;
import com.iit.gestionstages.entity.Role;
import com.iit.gestionstages.entity.Stage;
import com.iit.gestionstages.entity.StatutEtape;
import com.iit.gestionstages.entity.StatutStage;
import com.iit.gestionstages.entity.Utilisateur;
import com.iit.gestionstages.repository.UtilisateurRepository;
import com.iit.gestionstages.service.EnseignantService;
import com.iit.gestionstages.service.EntrepriseService;
import com.iit.gestionstages.service.EtudiantService;
import com.iit.gestionstages.service.StageService;
import com.iit.gestionstages.service.SuiviService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Component
@Profile("!test")
public class DonneesInitiales implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DonneesInitiales.class);

    private final UtilisateurRepository utilisateurRepository;
    private final PasswordEncoder passwordEncoder;
    private final EtudiantService etudiantService;
    private final EnseignantService enseignantService;
    private final EntrepriseService entrepriseService;
    private final StageService stageService;
    private final SuiviService suiviService;
    private final TransactionTemplate transactions;

    public DonneesInitiales(UtilisateurRepository utilisateurRepository,
                            PasswordEncoder passwordEncoder,
                            EtudiantService etudiantService,
                            EnseignantService enseignantService,
                            EntrepriseService entrepriseService,
                            StageService stageService,
                            SuiviService suiviService,
                            PlatformTransactionManager transactionManager) {
        this.utilisateurRepository = utilisateurRepository;
        this.passwordEncoder = passwordEncoder;
        this.etudiantService = etudiantService;
        this.enseignantService = enseignantService;
        this.entrepriseService = entrepriseService;
        this.stageService = stageService;
        this.suiviService = suiviService;
        this.transactions = new TransactionTemplate(transactionManager);
    }

    @Override
    public void run(String... args) {
        if (utilisateurRepository.count() > 0) {
            return;
        }
        transactions.executeWithoutResult(status -> charger());
        log.info("Données de démonstration chargées. Admin : admin / admin123");
    }

    private void charger() {
        Utilisateur admin = new Utilisateur();
        admin.setUsername("admin");
        admin.setPassword(passwordEncoder.encode("admin123"));
        admin.setRole(Role.ADMIN);
        admin.setNom("Ben Salah");
        admin.setPrenom("Amira");
        admin.setEmail("admin@iit.tn");
        admin.setActif(true);
        utilisateurRepository.save(admin);

        var karim = enseignantService.creer(enseignant("ENS001", "Haddad", "Karim", "karim.haddad@iit.tn", "Génie logiciel", "Maître assistant", "98111222"));
        var leila = enseignantService.creer(enseignant("ENS002", "Mansour", "Leila", "leila.mansour@iit.tn", "Systèmes d'information", "Maître de conférences", "98222333"));
        var yassine = etudiantService.creer(etudiant("ETU2026001", "Trabelsi", "Yassine", "yassine.trabelsi@iit.tn", "Génie logiciel", "3ème année", "22111222"));
        var ines = etudiantService.creer(etudiant("ETU2026002", "Gharbi", "Inès", "ines.gharbi@iit.tn", "Génie logiciel", "3ème année", "22333444"));
        etudiantService.creer(etudiant("ETU2026003", "Jaziri", "Omar", "omar.jaziri@iit.tn", "Systèmes d'information", "2ème année", "22555666"));

        var sofrecom = entrepriseService.creer(entreprise("Sofrecom Tunisie", "TIC", "Lac 2", "Tunis", "70111222", "contact@sofrecom.tn", "Sami Ben Ali"));
        var vermeg = entrepriseService.creer(entreprise("Vermeg", "Édition logicielle", "Les Berges du Lac", "Tunis", "71123456", "contact@vermeg.com", "Nada Cherif"));
        entrepriseService.creer(entreprise("Telnet Holding", "Technologie", "Route de l'Aéroport", "Sfax", "74222333", "contact@telnet.tn", "Hatem Kallel"));

        Stage stageYassine = stageService.creer(stage(
                yassine.getId(), karim.getId(), sofrecom.getId(),
                "Plateforme de suivi des incidents réseau",
                "Conception et réalisation d'une application de suivi des incidents pour l'équipe d'exploitation.",
                LocalDate.of(2026, 10, 5), LocalDate.of(2027, 1, 30), StatutStage.EN_COURS));
        stageService.creer(stage(
                ines.getId(), leila.getId(), vermeg.getId(),
                "Modernisation du portail client",
                "Refonte des parcours du portail et amélioration du suivi des demandes.",
                LocalDate.of(2026, 11, 2), LocalDate.of(2027, 2, 27), StatutStage.EN_COURS));

        EtapeStage cadrage = stageYassine.getEtapes().get(0);
        cadrage.setStatut(StatutEtape.VALIDEE);
        cadrage.setDateValidation(LocalDate.of(2026, 10, 20));
        cadrage.setCommentaireValidation("Cadrage clair, planning accepté par l'entreprise.");
        stageYassine.getEtapes().get(1).setStatut(StatutEtape.EN_COURS);

        ReunionForm reunion = new ReunionForm();
        reunion.setDateReunion(LocalDateTime.now().minusDays(6).withHour(10).withMinute(0).withSecond(0).withNano(0));
        reunion.setLieu("Sofrecom, salle Atlas");
        reunion.setObjet("Point d'avancement conception");
        reunion.setCompteRendu("Le modèle des incidents est validé. Prochaine étape : maquettes de l'écran de suivi.");
        suiviService.enregistrerReunion(stageYassine, karim, reunion);

        ObservationForm observation = new ObservationForm();
        observation.setContenu("Bonne maîtrise du sujet et des échanges avec le tuteur entreprise.");
        observation.setRecommandation("Documenter les règles de priorité des incidents avant de coder l'écran de suivi.");
        observation.setEtapeId(stageYassine.getEtapes().get(1).getId());
        suiviService.enregistrerObservation(stageYassine, karim, observation);
    }

    private EnseignantForm enseignant(String matricule, String nom, String prenom, String email, String specialite, String grade, String telephone) {
        EnseignantForm form = new EnseignantForm();
        form.setMatricule(matricule);
        form.setNom(nom);
        form.setPrenom(prenom);
        form.setEmail(email);
        form.setSpecialite(specialite);
        form.setGrade(grade);
        form.setTelephone(telephone);
        return form;
    }

    private EtudiantForm etudiant(String matricule, String nom, String prenom, String email, String filiere, String niveau, String telephone) {
        EtudiantForm form = new EtudiantForm();
        form.setMatricule(matricule);
        form.setNom(nom);
        form.setPrenom(prenom);
        form.setEmail(email);
        form.setFiliere(filiere);
        form.setNiveau(niveau);
        form.setTelephone(telephone);
        return form;
    }

    private EntrepriseForm entreprise(String nom, String secteur, String adresse, String ville, String telephone, String email, String tuteur) {
        EntrepriseForm form = new EntrepriseForm();
        form.setNom(nom);
        form.setSecteur(secteur);
        form.setAdresse(adresse);
        form.setVille(ville);
        form.setTelephone(telephone);
        form.setEmail(email);
        form.setNomTuteur(tuteur);
        return form;
    }

    private StageForm stage(Long etudiantId, Long enseignantId, Long entrepriseId, String sujet, String description,
                            LocalDate debut, LocalDate fin, StatutStage statut) {
        StageForm form = new StageForm();
        form.setEtudiantId(etudiantId);
        form.setEnseignantId(enseignantId);
        form.setEntrepriseId(entrepriseId);
        form.setSujet(sujet);
        form.setDescription(description);
        form.setDateDebut(debut);
        form.setDateFin(fin);
        form.setStatut(statut);
        return form;
    }
}

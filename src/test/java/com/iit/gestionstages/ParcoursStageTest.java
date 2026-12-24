package com.iit.gestionstages;

import com.iit.gestionstages.dto.LivrableForm;
import com.iit.gestionstages.entity.Role;
import com.iit.gestionstages.entity.Utilisateur;
import com.iit.gestionstages.repository.NotificationRepository;
import jakarta.persistence.EntityManager;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.ResultActions;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import com.iit.gestionstages.dto.AvancementForm;
import com.iit.gestionstages.dto.DecisionEtapeForm;
import com.iit.gestionstages.dto.EnseignantForm;
import com.iit.gestionstages.dto.EntrepriseForm;
import com.iit.gestionstages.dto.EtudiantForm;
import com.iit.gestionstages.dto.ObservationForm;
import com.iit.gestionstages.dto.ReunionForm;
import com.iit.gestionstages.dto.StageForm;
import com.iit.gestionstages.entity.Stage;
import com.iit.gestionstages.entity.StatutEtape;
import com.iit.gestionstages.entity.StatutStage;
import com.iit.gestionstages.exception.AccesRefuseException;
import com.iit.gestionstages.exception.RegleMetierException;
import com.iit.gestionstages.repository.EtapeStageRepository;
import com.iit.gestionstages.repository.ObservationRepository;
import com.iit.gestionstages.repository.StageRepository;
import com.iit.gestionstages.repository.UtilisateurRepository;
import com.iit.gestionstages.service.EnseignantService;
import com.iit.gestionstages.service.EntrepriseService;
import com.iit.gestionstages.service.EtudiantService;
import com.iit.gestionstages.service.StageService;
import com.iit.gestionstages.service.SuiviService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ParcoursStageTest {

    @Autowired private EtudiantService etudiantService;
    @Autowired private EnseignantService enseignantService;
    @Autowired private EntrepriseService entrepriseService;
    @Autowired private StageService stageService;
    @Autowired private SuiviService suiviService;
    @Autowired private StageRepository stageRepository;
    @Autowired private EtapeStageRepository etapeStageRepository;
    @Autowired private ObservationRepository observationRepository;
    @Autowired private UtilisateurRepository utilisateurRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private NotificationRepository notificationRepository;
    @Autowired private EntityManager entityManager;
    @Autowired private MockMvc mockMvc;

    @AfterEach
    void nettoyerSession() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void laPageDeConnexionEstPubliqueEtLAdminEstProtege() throws Exception {
        mockMvc.perform(get("/login")).andExpect(status().isOk());
        mockMvc.perform(get("/admin").header("Accept", "text/html"))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    void unEtudiantNePeutAvoirQuUnStageAvecCinqEtapes() {
        var etudiant = etudiantService.creer(etudiant("ETU1", "etudiant1@iit.tn"));
        var enseignant = enseignantService.creer(enseignant("ENS1", "ens1@iit.tn"));
        var entreprise = entrepriseService.creer(entreprise("Acme"));
        Stage stage = stageService.creer(stage(etudiant.getId(), enseignant.getId(), entreprise.getId()));

        assertThat(stage.getEtapes()).hasSize(5);
        assertThat(stage.getEtapes()).allSatisfy(etape -> assertThat(etape.getId()).isNotNull());
        assertThat(stage.getStatut()).isEqualTo(StatutStage.EN_COURS);
        assertThatThrownBy(() -> stageService.creer(stage(etudiant.getId(), enseignant.getId(), entreprise.getId())))
                .isInstanceOf(RegleMetierException.class);
    }

    @Test
    void lEtudiantSoumetUneEtapeQueLEncadrantValide() {
        var etudiant = etudiantService.creer(etudiant("ETU9", "etudiant9@iit.tn"));
        var enseignant = enseignantService.creer(enseignant("ENS9", "ens9@iit.tn"));
        var entreprise = entrepriseService.creer(entreprise("Northwind"));
        Stage stage = stageService.creer(stage(etudiant.getId(), enseignant.getId(), entreprise.getId()));
        Long etapeId = stage.getEtapes().get(0).getId();

        authentifier("ETU9");
        AvancementForm avancement = new AvancementForm();
        avancement.setPourcentage(35);
        avancement.setDescription("Note de cadrage remise au tuteur.");
        avancement.setEtapeId(etapeId);
        avancement.setSoumettre(true);
        suiviService.declarerAvancement(avancement);

        authentifier("ENS9");
        DecisionEtapeForm decision = new DecisionEtapeForm();
        decision.setStatut(StatutEtape.VALIDEE);
        decision.setCommentaire("Cadrage accepté.");
        suiviService.decider(etapeId, decision);

        assertThat(etapeStageRepository.findById(etapeId).orElseThrow().getStatut()).isEqualTo(StatutEtape.VALIDEE);
        assertThat(stageRepository.findById(stage.getId()).orElseThrow().getProgression()).isEqualTo(20);
    }

    @Test
    void unAutreEnseignantNePeutPasCommenterLeStage() {
        var etudiant = etudiantService.creer(etudiant("ETU3", "etudiant3@iit.tn"));
        var titulaire = enseignantService.creer(enseignant("ENS3", "ens3@iit.tn"));
        enseignantService.creer(enseignant("ENS4", "ens4@iit.tn"));
        var entreprise = entrepriseService.creer(entreprise("Globex"));
        Stage stage = stageService.creer(stage(etudiant.getId(), titulaire.getId(), entreprise.getId()));

        authentifier("ENS4");
        ObservationForm observation = new ObservationForm();
        observation.setContenu("Tentative hors affectation.");
        assertThatThrownBy(() -> suiviService.commenter(stage.getId(), observation))
                .isInstanceOf(AccesRefuseException.class);
    }

    @Test
    void supprimerUnStageSupprimeAussiLeSuivi() {
        var etudiant = etudiantService.creer(etudiant("ETU5", "etudiant5@iit.tn"));
        var enseignant = enseignantService.creer(enseignant("ENS5", "ens5@iit.tn"));
        var entreprise = entrepriseService.creer(entreprise("Initech"));
        Stage stage = stageService.creer(stage(etudiant.getId(), enseignant.getId(), entreprise.getId()));
        ObservationForm observation = new ObservationForm();
        observation.setContenu("Point de départ correct.");
        observation.setEtapeId(stage.getEtapes().get(0).getId());
        suiviService.enregistrerObservation(stage, enseignant, observation);

        stageService.supprimer(stage.getId());

        assertThat(stageRepository.findById(stage.getId())).isEmpty();
        assertThat(etapeStageRepository.count()).isZero();
        assertThat(observationRepository.count()).isZero();
    }

    @Test
    void lApiCreeUnEtudiantPourLAdministrateur() throws Exception {
        mockMvc.perform(post("/api/etudiants")
                        .with(user("admin").roles("ADMIN"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"matricule":"ETUAPI","nom":"Test","prenom":"Sara","email":"sara.api@iit.tn","filiere":"Génie logiciel","niveau":"3ème année"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.matricule").value("ETUAPI"));
    }

    @Test
    void leTableauDeBordAfficheLActiviteEtLesFilieres() throws Exception {
        mockMvc.perform(get("/admin").with(user("admin").roles("ADMIN"))).andExpect(status().isOk());

        var etudiant = etudiantService.creer(etudiant("ETU7", "etudiant7@iit.tn"));
        var enseignant = enseignantService.creer(enseignant("ENS7", "ens7@iit.tn"));
        var entreprise = entrepriseService.creer(entreprise("Umbrella"));
        Stage stage = stageService.creer(stage(etudiant.getId(), enseignant.getId(), entreprise.getId()));
        ObservationForm observation = new ObservationForm();
        observation.setContenu("Bon démarrage.");
        suiviService.enregistrerObservation(stage, enseignant, observation);

        String page = mockMvc.perform(get("/admin").param("mois", "12").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(page).contains("Nouvelle observation", "par Karim Haddad", "data-nom=\"Génie logiciel\"", "id=\"tableaux\"", "<div class=\"l\">Enseignants</div>");
        assertThat(page).doesNotContain("Interface CSR");
    }

    @Test
    void chacunNeVoitQueLesReunionsDeSesStages() throws Exception {
        var titulaire = enseignantService.creer(enseignant("ENS11", "ens11@iit.tn"));
        enseignantService.creer(enseignant("ENS12", "ens12@iit.tn"));
        var etudiant = etudiantService.creer(etudiant("ETU11", "etudiant11@iit.tn"));
        etudiantService.creer(etudiant("ETU12", "etudiant12@iit.tn"));
        var entreprise = entrepriseService.creer(entreprise("Hooli"));
        Stage stage = stageService.creer(stage(etudiant.getId(), titulaire.getId(), entreprise.getId()));
        ReunionForm form = new ReunionForm();
        form.setDateReunion(LocalDateTime.now().plusDays(2));
        form.setLieu("Salle B12");
        form.setObjet("Point intermédiaire");
        suiviService.enregistrerReunion(stage, titulaire, form);

        assertThat(page("/reunions", "ENS11", "ENSEIGNANT")).contains("Point intermédiaire", "/enseignant/stages/" + stage.getId());
        assertThat(page("/reunions", "ETU11", "ETUDIANT")).contains("Point intermédiaire");
        assertThat(page("/reunions", "ENS12", "ENSEIGNANT")).doesNotContain("Point intermédiaire");
        assertThat(page("/reunions", "ETU12", "ETUDIANT")).doesNotContain("Point intermédiaire");
    }

    @Test
    void lesStatistiquesSontReserveesALAdministrateur() throws Exception {
        assertThat(page("/admin/statistiques", "admin", "ADMIN")).contains("Stages par statut", "Suspendu");
        mockMvc.perform(get("/admin/statistiques").with(user("ETU1").roles("ETUDIANT")))
                .andExpect(status().isForbidden());
    }

    @Test
    void leMotDePasseNeChangeQuAvecLActuelEtUneConfirmationIdentique() throws Exception {
        etudiantService.creer(etudiant("ETU13", "etudiant13@iit.tn"));
        assertThat(page("/profil", "ETU13", "ETUDIANT")).contains("etudiant13@iit.tn");

        assertThat(changerMotDePasse("mauvais", "nouveau-secret", "nouveau-secret")).isEqualTo(200);
        assertThat(changerMotDePasse("etu123", "nouveau-secret", "autre-secret")).isEqualTo(200);
        assertThat(changerMotDePasse("etu123", "court", "court")).isEqualTo(200);
        assertThat(motDePasseValide("etu123")).isTrue();

        assertThat(changerMotDePasse("etu123", "nouveau-secret", "nouveau-secret")).isEqualTo(302);
        assertThat(motDePasseValide("nouveau-secret")).isTrue();
    }

    @Test
    void laFicheDuStagePermetDeChangerLAffectation() throws Exception {
        var ancien = enseignantService.creer(enseignant("ENS21", "ens21@iit.tn"));
        var nouveau = enseignantService.creer(enseignant("ENS22", "ens22@iit.tn"));
        var etudiant = etudiantService.creer(etudiant("ETU21", "etudiant21@iit.tn"));
        var entreprise = entrepriseService.creer(entreprise("Stark"));
        Stage stage = stageService.creer(stage(etudiant.getId(), ancien.getId(), entreprise.getId()));
        String url = "/admin/stages/" + stage.getId();

        // Un champ date HTML n'accepte que le format ISO : sinon il s'affiche vide et bloque l'enregistrement.
        assertThat(page(url, "admin", "ADMIN")).contains("value=\"2026-10-01\"", "value=\"2027-01-31\"");

        var modification = post(url).with(user("admin").roles("ADMIN")).with(csrf())
                .param("etudiantId", etudiant.getId().toString())
                .param("entrepriseId", entreprise.getId().toString())
                .param("enseignantId", nouveau.getId().toString())
                .param("sujet", "Application de suivi")
                .param("dateDebut", "2026-10-01");
        String refus = mockMvc.perform(modification).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(refus).contains("Modifications non enregistrées", "La date de fin est obligatoire");

        mockMvc.perform(modification.param("dateFin", "2027-01-31")).andExpect(status().is3xxRedirection());
        assertThat(stageRepository.findById(stage.getId()).orElseThrow().getEnseignant().getId()).isEqualTo(nouveau.getId());
    }

    @Test
    void lesNotificationsVontAuxPersonnesConcerneesEtSeMarquentLues() throws Exception {
        Utilisateur admin = new Utilisateur();
        admin.setUsername("ADM30");
        admin.setPassword("x");
        admin.setRole(Role.ADMIN);
        admin.setNom("Admin");
        admin.setPrenom("Test");
        admin.setEmail("adm30@iit.tn");
        utilisateurRepository.save(admin);
        var enseignant = enseignantService.creer(enseignant("ENS30", "ens30@iit.tn"));
        var etudiant = etudiantService.creer(etudiant("ETU30", "etudiant30@iit.tn"));
        var entreprise = entrepriseService.creer(entreprise("Wayne"));
        Stage stage = stageService.creer(stage(etudiant.getId(), enseignant.getId(), entreprise.getId()));

        authentifier("ETU30");
        LivrableForm livrable = new LivrableForm();
        livrable.setTitre("Cahier des charges");
        livrable.setLien("https://exemple.iit/cdc");
        suiviService.deposerLivrable(livrable);
        SecurityContextHolder.clearContext();

        assertThat(nonLues("ENS30")).isEqualTo(2);
        assertThat(nonLues("ADM30")).isEqualTo(1);
        assertThat(nonLues("ETU30")).isEqualTo(1);
        assertThat(page("/notifications", "ENS30", "ENSEIGNANT"))
                .contains("Cahier des charges", "/enseignant/stages/" + stage.getId(), "Notifications, 2 non lues");
        assertThat(page("/notifications", "ETU30", "ETUDIANT")).doesNotContain("Cahier des charges");

        mockMvc.perform(post("/notifications/lues").with(user("ENS30").roles("ENSEIGNANT")).with(csrf()))
                .andExpect(status().isNoContent());
        assertThat(nonLues("ENS30")).isZero();
        assertThat(nonLues("ADM30")).isEqualTo(1);

        stageService.supprimer(stage.getId());
        assertThat(nonLues("ADM30")).isZero();
    }

    @Test
    void laRechercheIgnoreLesAccentsEtRespecteLesDroits() throws Exception {
        Utilisateur admin = new Utilisateur();
        admin.setUsername("ADM31");
        admin.setPassword("x");
        admin.setRole(Role.ADMIN);
        admin.setNom("Admin");
        admin.setPrenom("Test");
        admin.setEmail("adm31@iit.tn");
        utilisateurRepository.save(admin);
        var enseignant = enseignantService.creer(enseignant("ENS31", "ens31@iit.tn"));
        enseignantService.creer(enseignant("ENS32", "ens32@iit.tn"));
        var etudiant = etudiantService.creer(etudiant("ETU31", "etudiant31@iit.tn"));
        var entreprise = entrepriseService.creer(entreprise("Énergie Plus"));
        Stage stage = stageService.creer(stage(etudiant.getId(), enseignant.getId(), entreprise.getId()));

        assertThat(page("/api/tableau", "ADM31", "ADMIN")).contains("ETU31", "ENS31", "\"stages\":[{");
        assertThat(page("/api/recherche?q=energie", "ADM31", "ADMIN"))
                .contains("/admin/entreprises/" + entreprise.getId(), "/admin/stages/" + stage.getId());
        assertThat(page("/api/recherche?q=energie", "ENS31", "ENSEIGNANT"))
                .contains("/enseignant/stages/" + stage.getId()).doesNotContain("/admin/");
        assertThat(page("/api/recherche?q=energie", "ENS32", "ENSEIGNANT")).isEqualTo("[]");
        assertThat(page("/api/recherche?q=e", "ADM31", "ADMIN")).isEqualTo("[]");
    }

    @Test
    void laPhotoDeProfilEstRecadreeEtPropreAChacun() throws Exception {
        var etudiant = etudiantService.creer(etudiant("ETU32", "etudiant32@iit.tn"));
        etudiantService.creer(etudiant("ETU33", "etudiant33@iit.tn"));
        ByteArrayOutputStream png = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(500, 200, BufferedImage.TYPE_INT_ARGB), "png", png);

        envoyerPhoto("pas une image".getBytes()).andExpect(flash().attributeExists("erreur"));
        mockMvc.perform(get("/profil/photo").with(user("ETU32").roles("ETUDIANT"))).andExpect(status().isNotFound());

        envoyerPhoto(png.toByteArray()).andExpect(flash().attributeExists("succes"));
        byte[] photo = mockMvc.perform(get("/profil/photo").with(user("ETU32").roles("ETUDIANT")))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        BufferedImage image = ImageIO.read(new ByteArrayInputStream(photo));
        assertThat(image.getWidth()).isEqualTo(320);
        assertThat(image.getHeight()).isEqualTo(320);
        assertThat(page("/profil", "ETU32", "ETUDIANT")).contains("/profil/photo?v=");
        mockMvc.perform(get("/profil/photo").with(user("ETU33").roles("ETUDIANT"))).andExpect(status().isNotFound());

        entityManager.flush();
        entityManager.clear();
        etudiantService.supprimer(etudiant.getId());
        entityManager.flush();
        assertThat(entityManager.createQuery("select count(p) from PhotoProfil p", Long.class).getSingleResult()).isZero();
    }

    @Test
    void unStageInexistantAfficheUnePageDErreurLisible() throws Exception {
        assertThat(page("/admin/stages/999999", "admin", "ADMIN")).contains("Stage introuvable.");
    }

    @Test
    void lesPopupsAdminSOuvrentPourModifierEtEnCasDErreur() throws Exception {
        var etudiant = etudiantService.creer(etudiant("ETU40", "etudiant40@iit.tn"));
        var enseignant = enseignantService.creer(enseignant("ENS40", "ens40@iit.tn"));
        var entreprise = entrepriseService.creer(entreprise("Oscorp"));

        assertThat(page("/admin/etudiants", "admin", "ADMIN")).contains("Nouvel étudiant").doesNotContain(POPUP_OUVERTE, "data-retour");
        assertThat(page("/admin/etudiants/" + etudiant.getId(), "admin", "ADMIN"))
                .contains(POPUP_OUVERTE, "Modifier l’étudiant", "value=\"ETU40\"", "data-retour=\"/admin/etudiants\"");
        assertThat(page("/admin/enseignants/" + enseignant.getId(), "admin", "ADMIN")).contains(POPUP_OUVERTE, "value=\"ENS40\"");
        assertThat(page("/admin/entreprises/" + entreprise.getId(), "admin", "ADMIN")).contains(POPUP_OUVERTE, "value=\"Oscorp\"");
        assertThat(page("/admin/stages", "admin", "ADMIN")).contains("Ouvrir un stage", "ETU40").doesNotContain(POPUP_OUVERTE, "Ajouter un étudiant");
        Stage stage = stageService.creer(stage(etudiant.getId(), enseignant.getId(), entreprise.getId()));
        assertThat(page("/admin/stages/" + stage.getId(), "admin", "ADMIN")).doesNotContain(POPUP_OUVERTE);
        assertThat(page("/admin/stages", "admin", "ADMIN")).contains("Ajouter un étudiant", "/admin/etudiants?nouveau=oui");
        assertThat(page("/admin/stages/" + stage.getId() + "?modifier=oui", "admin", "ADMIN")).contains(POPUP_OUVERTE);

        assertThat(envoyer("/admin/etudiants", "admin", "ADMIN", "nom", "Saisie en cours")).contains(POPUP_OUVERTE, "Saisie en cours");
        assertThat(envoyer("/admin/etudiants/" + etudiant.getId(), "admin", "ADMIN", "nom", "Saisie en cours"))
                .contains(POPUP_OUVERTE, "Saisie en cours", "Modifier l’étudiant");
        assertThat(envoyer("/admin/enseignants/" + enseignant.getId(), "admin", "ADMIN", "nom", "")).contains(POPUP_OUVERTE);
        assertThat(envoyer("/admin/entreprises/" + entreprise.getId(), "admin", "ADMIN", "nom", "")).contains(POPUP_OUVERTE);
        assertThat(envoyer("/admin/stages", "admin", "ADMIN", "sujet", "Sujet en cours")).contains(POPUP_OUVERTE, "Sujet en cours");
    }

    @Test
    void leLienDuLivrableEstVisibleParLEtudiantEtSonEncadrant() throws Exception {
        var enseignant = enseignantService.creer(enseignant("ENS60", "ens60@iit.tn"));
        var etudiant = etudiantService.creer(etudiant("ETU60", "etudiant60@iit.tn"));
        var entreprise = entrepriseService.creer(entreprise("Aperture"));
        Stage stage = stageService.creer(stage(etudiant.getId(), enseignant.getId(), entreprise.getId()));
        mockMvc.perform(post("/etudiant/livrables").param("titre", "Rapport").param("lien", "https://exemple.iit/rapport")
                .with(user("ETU60").roles("ETUDIANT")).with(csrf())).andExpect(status().is3xxRedirection());
        entityManager.flush();
        entityManager.clear();

        String lienVisible = ">https://exemple.iit/rapport</a>";
        assertThat(page("/etudiant", "ETU60", "ETUDIANT")).contains(lienVisible);
        assertThat(page("/enseignant/stages/" + stage.getId(), "ENS60", "ENSEIGNANT")).contains(lienVisible);
        for (String refuse : new String[]{"javascript:alert(1)", "www.exemple.iit"}) {
            assertThat(envoyer("/etudiant/livrables", "ETU60", "ETUDIANT", "lien", refuse))
                    .contains(POPUP_OUVERTE, "Le lien doit commencer par http:// ou https://");
        }
    }

    @Test
    void lesCommentairesDEtapeApparaissentDansLesObservations() throws Exception {
        var titulaire = enseignantService.creer(enseignant("ENS70", "ens70@iit.tn"));
        enseignantService.creer(enseignant("ENS71", "ens71@iit.tn"));
        var etudiant = etudiantService.creer(etudiant("ETU70", "etudiant70@iit.tn"));
        etudiantService.creer(etudiant("ETU71", "etudiant71@iit.tn"));
        var entreprise = entrepriseService.creer(entreprise("Initech"));
        Stage stage = stageService.creer(stage(etudiant.getId(), titulaire.getId(), entreprise.getId()));
        ObservationForm observation = new ObservationForm();
        observation.setContenu("Bon rythme");
        suiviService.enregistrerObservation(stage, titulaire, observation);
        // Commentaire d'avant la page Observations : il n'existe que sur l'étape.
        stage.getEtapes().get(0).setCommentaireValidation("Ancien commentaire");
        entityManager.flush();
        mockMvc.perform(post("/enseignant/etapes/" + stage.getEtapes().get(2).getId() + "/decision")
                        .param("statut", "VALIDEE").param("commentaire", "Bravo mais continue")
                        .with(user("ENS70").roles("ENSEIGNANT")).with(csrf()))
                .andExpect(status().is3xxRedirection());
        entityManager.flush();
        entityManager.clear();

        assertThat(page("/etudiant", "ETU70", "ETUDIANT")).contains("Bravo mais continue").doesNotContain("Bon rythme");
        String observations = page("/observations", "ETU70", "ETUDIANT");
        assertThat(observations).containsOnlyOnce("Bravo mais continue").contains("Bon rythme", "Ancien commentaire");
        assertThat(observations.indexOf("Bravo mais continue")).isLessThan(observations.indexOf("Bon rythme"));
        assertThat(page("/observations", "ENS70", "ENSEIGNANT")).contains("Bravo mais continue", "/enseignant/stages/" + stage.getId());
        assertThat(page("/observations", "ENS71", "ENSEIGNANT")).doesNotContain("Bravo mais continue", "Ancien commentaire", "Bon rythme");
        assertThat(page("/observations", "ETU71", "ETUDIANT")).doesNotContain("Bravo mais continue", "Ancien commentaire", "Bon rythme");
    }

    @Test
    void chaqueNotificationOuvreLaPageConcernee() throws Exception {
        Utilisateur admin = new Utilisateur();
        admin.setUsername("ADM80");
        admin.setPassword("x");
        admin.setRole(Role.ADMIN);
        admin.setNom("Admin");
        admin.setPrenom("Test");
        admin.setEmail("adm80@iit.tn");
        utilisateurRepository.save(admin);
        var enseignant = enseignantService.creer(enseignant("ENS80", "ens80@iit.tn"));
        var etudiant = etudiantService.creer(etudiant("ETU80", "etudiant80@iit.tn"));
        var entreprise = entrepriseService.creer(entreprise("Soylent"));
        Stage stage = stageService.creer(stage(etudiant.getId(), enseignant.getId(), entreprise.getId()));
        ReunionForm reunion = new ReunionForm();
        reunion.setDateReunion(LocalDateTime.now().plusDays(1));
        reunion.setLieu("B12");
        reunion.setObjet("Point");
        suiviService.enregistrerReunion(stage, enseignant, reunion);
        ObservationForm observation = new ObservationForm();
        observation.setContenu("Bien");
        suiviService.enregistrerObservation(stage, enseignant, observation);
        String etape = stage.getEtapes().get(0).getId().toString();
        mockMvc.perform(post("/etudiant/livrables").param("titre", "Rapport").param("lien", "https://exemple.iit/r")
                .with(user("ETU80").roles("ETUDIANT")).with(csrf())).andExpect(status().is3xxRedirection());
        for (String soumettre : new String[]{"false", "true"}) {
            mockMvc.perform(post("/etudiant/avancements").param("pourcentage", "30").param("description", "Suite")
                    .param("etapeId", etape).param("soumettre", soumettre)
                    .with(user("ETU80").roles("ETUDIANT")).with(csrf())).andExpect(status().is3xxRedirection());
        }
        mockMvc.perform(post("/enseignant/etapes/" + etape + "/decision").param("statut", "VALIDEE")
                .with(user("ENS80").roles("ENSEIGNANT")).with(csrf())).andExpect(status().is3xxRedirection());
        entityManager.flush();
        entityManager.clear();

        assertThat(liensNotifications("ETU80", "ETUDIANT")).contains("/reunions", "/observations", "/etudiant#etapes", "/etudiant");
        String suivi = "/enseignant/stages/" + stage.getId();
        assertThat(liensNotifications("ENS80", "ENSEIGNANT")).contains(suivi + "#livrables", suivi + "#avancements", suivi + "#etapes", suivi);
        String dossier = "/admin/stages/" + stage.getId();
        assertThat(liensNotifications("ADM80", "ADMIN"))
                .contains("/reunions", "/observations", dossier + "#livrables", dossier + "#avancements", dossier + "#etapes");
        assertThat(page("/etudiant", "ETU80", "ETUDIANT")).contains("id=\"etapes\"");
        assertThat(page(suivi, "ENS80", "ENSEIGNANT")).contains("id=\"livrables\"", "id=\"avancements\"", "id=\"etapes\"");
        assertThat(page(dossier, "ADM80", "ADMIN")).contains("id=\"livrables\"", "id=\"avancements\"", "id=\"etapes\"", "https://exemple.iit/r");
    }

    private java.util.List<String> liensNotifications(String username, String role) throws Exception {
        return java.util.regex.Pattern.compile("class=\"notif [^\"]*\" href=\"([^\"]+)\"|href=\"([^\"]+)\" class=\"notif |class=\"notif\"[^>]*href=\"([^\"]+)\"")
                .matcher(page("/notifications", username, role)).results()
                .map(r -> r.group(1) != null ? r.group(1) : r.group(2) != null ? r.group(2) : r.group(3)).toList();
    }

    @Test
    void lesPopupsDeSuiviGardentLaSaisieEnCasDErreur() throws Exception {
        var enseignant = enseignantService.creer(enseignant("ENS41", "ens41@iit.tn"));
        var etudiant = etudiantService.creer(etudiant("ETU41", "etudiant41@iit.tn"));
        var entreprise = entrepriseService.creer(entreprise("Tyrell"));
        Stage stage = stageService.creer(stage(etudiant.getId(), enseignant.getId(), entreprise.getId()));
        String url = "/enseignant/stages/" + stage.getId();

        assertThat(page("/etudiant", "ETU41", "ETUDIANT")).contains("popup-avancement", "popup-livrable").doesNotContain(POPUP_OUVERTE);
        assertThat(page(url, "ENS41", "ENSEIGNANT")).contains("popup-reunion", "popup-observation", "popup-decision").doesNotContain(POPUP_OUVERTE);

        assertThat(envoyer("/etudiant/livrables", "ETU41", "ETUDIANT", "titre", "Titre en cours")).containsOnlyOnce(POPUP_OUVERTE).contains("Titre en cours");
        assertThat(envoyer("/etudiant/avancements", "ETU41", "ETUDIANT", "description", "Texte en cours")).containsOnlyOnce(POPUP_OUVERTE).contains("Texte en cours");
        assertThat(envoyer(url + "/reunions", "ENS41", "ENSEIGNANT", "objet", "Objet en cours")).containsOnlyOnce(POPUP_OUVERTE).contains("Objet en cours");
        assertThat(envoyer(url + "/observations", "ENS41", "ENSEIGNANT", "recommandation", "Conseil en cours")).containsOnlyOnce(POPUP_OUVERTE).contains("Conseil en cours");
    }

    private static final String POPUP_OUVERTE = "data-ouvrir=\"true\"";

    private String envoyer(String url, String username, String role, String champ, String valeur) throws Exception {
        return mockMvc.perform(post(url).param(champ, valeur).with(user(username).roles(role)).with(csrf()))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    }

    @Test
    void laListeDesEtudiantsAfficheLeurAvancement() throws Exception {
        var enseignant = enseignantService.creer(enseignant("ENS50", "ens50@iit.tn"));
        var etudiant = etudiantService.creer(etudiant("ETU50", "etudiant50@iit.tn"));
        etudiantService.creer(etudiant("ETU51", "etudiant51@iit.tn"));
        var entreprise = entrepriseService.creer(entreprise("Cyberdyne"));
        stageService.creer(stage(etudiant.getId(), enseignant.getId(), entreprise.getId()));
        mockMvc.perform(post("/etudiant/avancements").param("pourcentage", "37").param("description", "Maquettes")
                .with(user("ETU50").roles("ETUDIANT")).with(csrf())).andExpect(status().is3xxRedirection());
        entityManager.flush();
        entityManager.clear();

        assertThat(page("/admin/etudiants", "admin", "ADMIN")).contains("Avancement", "Déclaré : 37%", "Aucun stage");
    }

    private ResultActions envoyerPhoto(byte[] contenu) throws Exception {
        return mockMvc.perform(multipart("/profil/photo").file(new MockMultipartFile("photo", "photo.png", "image/png", contenu))
                .with(user("ETU32").roles("ETUDIANT")).with(csrf()));
    }

    private long nonLues(String username) {
        return notificationRepository.countByDestinataireUsernameAndLueFalse(username);
    }

    private String page(String url, String username, String role) throws Exception {
        return mockMvc.perform(get(url).with(user(username).roles(role)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
    }

    private int changerMotDePasse(String actuel, String nouveau, String confirmation) throws Exception {
        return mockMvc.perform(post("/profil/mot-de-passe").with(user("ETU13").roles("ETUDIANT")).with(csrf())
                        .param("actuel", actuel).param("nouveau", nouveau).param("confirmation", confirmation))
                .andReturn().getResponse().getStatus();
    }

    private boolean motDePasseValide(String motDePasse) {
        return passwordEncoder.matches(motDePasse, utilisateurRepository.findByUsername("ETU13").orElseThrow().getPassword());
    }

    private void authentifier(String username) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(username, "secret", List.of()));
    }

    private EtudiantForm etudiant(String matricule, String email) {
        EtudiantForm form = new EtudiantForm();
        form.setMatricule(matricule);
        form.setNom("Ben Ali");
        form.setPrenom("Sara");
        form.setEmail(email);
        form.setFiliere("Génie logiciel");
        form.setNiveau("3ème année");
        return form;
    }

    private EnseignantForm enseignant(String matricule, String email) {
        EnseignantForm form = new EnseignantForm();
        form.setMatricule(matricule);
        form.setNom("Haddad");
        form.setPrenom("Karim");
        form.setEmail(email);
        form.setSpecialite("Génie logiciel");
        form.setGrade("Maître assistant");
        return form;
    }

    private EntrepriseForm entreprise(String nom) {
        EntrepriseForm form = new EntrepriseForm();
        form.setNom(nom);
        form.setSecteur("TIC");
        form.setAdresse("Centre urbain");
        form.setVille("Tunis");
        return form;
    }

    private StageForm stage(Long etudiantId, Long enseignantId, Long entrepriseId) {
        StageForm form = new StageForm();
        form.setEtudiantId(etudiantId);
        form.setEnseignantId(enseignantId);
        form.setEntrepriseId(entrepriseId);
        form.setSujet("Application de suivi");
        form.setDescription("Sujet de test");
        form.setDateDebut(LocalDate.of(2026, 10, 1));
        form.setDateFin(LocalDate.of(2027, 1, 31));
        return form;
    }
}

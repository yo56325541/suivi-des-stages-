package com.iit.gestionstages.web;

import com.iit.gestionstages.dto.EnseignantForm;
import com.iit.gestionstages.dto.EntrepriseForm;
import com.iit.gestionstages.dto.EtudiantForm;
import com.iit.gestionstages.dto.StageForm;
import com.iit.gestionstages.entity.Enseignant;
import com.iit.gestionstages.entity.Entreprise;
import com.iit.gestionstages.entity.Etudiant;
import com.iit.gestionstages.entity.Stage;
import com.iit.gestionstages.entity.StatutStage;
import com.iit.gestionstages.exception.RegleMetierException;
import com.iit.gestionstages.service.EnseignantService;
import com.iit.gestionstages.service.EntrepriseService;
import com.iit.gestionstages.service.EtudiantService;
import com.iit.gestionstages.service.StageService;
import com.iit.gestionstages.service.StatistiqueService;
import com.iit.gestionstages.service.TableauBordService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final EtudiantService etudiantService;
    private final EnseignantService enseignantService;
    private final EntrepriseService entrepriseService;
    private final StageService stageService;
    private final StatistiqueService statistiqueService;
    private final TableauBordService tableauBordService;

    public AdminController(EtudiantService etudiantService,
                           EnseignantService enseignantService,
                           EntrepriseService entrepriseService,
                           StageService stageService,
                           StatistiqueService statistiqueService,
                           TableauBordService tableauBordService) {
        this.etudiantService = etudiantService;
        this.enseignantService = enseignantService;
        this.entrepriseService = entrepriseService;
        this.stageService = stageService;
        this.statistiqueService = statistiqueService;
        this.tableauBordService = tableauBordService;
    }

    @GetMapping
    public String tableau(@RequestParam(defaultValue = "6") int mois, Model model) {
        int periode = mois == 12 ? 12 : 6;
        model.addAttribute("stats", statistiqueService.calculer());
        model.addAttribute("periode", periode);
        model.addAttribute("evolution", tableauBordService.evolution(periode));
        model.addAttribute("filieres", tableauBordService.repartitionParFiliere());
        model.addAttribute("activites", tableauBordService.activiteRecente());
        return "admin/dashboard";
    }

    @GetMapping("/statistiques")
    public String statistiques(Model model) {
        model.addAttribute("stats", statistiqueService.calculer());
        model.addAttribute("evolution", tableauBordService.evolution(12));
        model.addAttribute("filieres", tableauBordService.repartitionParFiliere());
        model.addAttribute("groupes", tableauBordService.groupesStatistiques());
        return "admin/statistiques";
    }

    @GetMapping("/etudiants")
    public String etudiants(Model model) {
        preparerEtudiants(model);
        return "admin/etudiants";
    }

    @PostMapping("/etudiants")
    public String creerEtudiant(@Valid @ModelAttribute("form") EtudiantForm form, BindingResult result, Model model) {
        if (result.hasErrors()) {
            preparerEtudiants(model);
            return "admin/etudiants";
        }
        try {
            etudiantService.creer(form);
            model.addAttribute("succes", messageCompte("Étudiant enregistré", form.getMatricule(), etudiantService.motDePasseGenere(form), EtudiantService.MOT_DE_PASSE_INITIAL));
        } catch (RegleMetierException ex) {
            result.reject("metier", ex.getMessage());
        }
        preparerEtudiants(model);
        if (result.hasErrors()) {
            return "admin/etudiants";
        }
        model.addAttribute("form", new EtudiantForm());
        return "admin/etudiants";
    }

    @GetMapping("/etudiants/{id}")
    public String editerEtudiant(@PathVariable Long id, Model model) {
        model.addAttribute("identifiant", id);
        model.addAttribute("form", versFormulaire(etudiantService.trouver(id)));
        preparerEtudiants(model);
        return "admin/etudiants";
    }

    @PostMapping("/etudiants/{id}")
    public String modifierEtudiant(@PathVariable Long id, @Valid @ModelAttribute("form") EtudiantForm form,
                                   BindingResult result, Model model, RedirectAttributes redirect) {
        model.addAttribute("identifiant", id);
        if (result.hasErrors()) {
            preparerEtudiants(model);
            return "admin/etudiants";
        }
        try {
            etudiantService.modifier(id, form);
            redirect.addFlashAttribute("succes", "Étudiant mis à jour.");
            return "redirect:/admin/etudiants";
        } catch (RegleMetierException ex) {
            result.reject("metier", ex.getMessage());
            preparerEtudiants(model);
            return "admin/etudiants";
        }
    }

    @PostMapping("/etudiants/{id}/supprimer")
    public String supprimerEtudiant(@PathVariable Long id, RedirectAttributes redirect) {
        return supprimer(() -> etudiantService.supprimer(id), "Étudiant supprimé.", redirect, "/admin/etudiants");
    }

    @GetMapping("/enseignants")
    public String enseignants(Model model) {
        preparerEnseignants(model);
        return "admin/enseignants";
    }

    @PostMapping("/enseignants")
    public String creerEnseignant(@Valid @ModelAttribute("form") EnseignantForm form, BindingResult result, Model model) {
        if (result.hasErrors()) {
            preparerEnseignants(model);
            return "admin/enseignants";
        }
        try {
            enseignantService.creer(form);
            model.addAttribute("succes", messageCompte("Enseignant enregistré", form.getMatricule(), form.getMotDePasse() == null || form.getMotDePasse().isBlank(), EnseignantService.MOT_DE_PASSE_INITIAL));
            model.addAttribute("form", new EnseignantForm());
        } catch (RegleMetierException ex) {
            result.reject("metier", ex.getMessage());
        }
        preparerEnseignants(model);
        return "admin/enseignants";
    }

    @GetMapping("/enseignants/{id}")
    public String editerEnseignant(@PathVariable Long id, Model model) {
        model.addAttribute("identifiant", id);
        model.addAttribute("form", versFormulaire(enseignantService.trouver(id)));
        preparerEnseignants(model);
        return "admin/enseignants";
    }

    @PostMapping("/enseignants/{id}")
    public String modifierEnseignant(@PathVariable Long id, @Valid @ModelAttribute("form") EnseignantForm form,
                                     BindingResult result, Model model, RedirectAttributes redirect) {
        model.addAttribute("identifiant", id);
        if (result.hasErrors()) {
            preparerEnseignants(model);
            return "admin/enseignants";
        }
        try {
            enseignantService.modifier(id, form);
            redirect.addFlashAttribute("succes", "Enseignant mis à jour.");
            return "redirect:/admin/enseignants";
        } catch (RegleMetierException ex) {
            result.reject("metier", ex.getMessage());
            preparerEnseignants(model);
            return "admin/enseignants";
        }
    }

    @PostMapping("/enseignants/{id}/supprimer")
    public String supprimerEnseignant(@PathVariable Long id, RedirectAttributes redirect) {
        return supprimer(() -> enseignantService.supprimer(id), "Enseignant supprimé.", redirect, "/admin/enseignants");
    }

    @GetMapping("/entreprises")
    public String entreprises(Model model) {
        preparerEntreprises(model);
        return "admin/entreprises";
    }

    @PostMapping("/entreprises")
    public String creerEntreprise(@Valid @ModelAttribute("form") EntrepriseForm form, BindingResult result, Model model) {
        if (result.hasErrors()) {
            preparerEntreprises(model);
            return "admin/entreprises";
        }
        try {
            entrepriseService.creer(form);
            model.addAttribute("succes", "Entreprise enregistrée.");
            model.addAttribute("form", new EntrepriseForm());
        } catch (RegleMetierException ex) {
            result.reject("metier", ex.getMessage());
        }
        preparerEntreprises(model);
        return "admin/entreprises";
    }

    @GetMapping("/entreprises/{id}")
    public String editerEntreprise(@PathVariable Long id, Model model) {
        model.addAttribute("identifiant", id);
        model.addAttribute("form", versFormulaire(entrepriseService.trouver(id)));
        preparerEntreprises(model);
        return "admin/entreprises";
    }

    @PostMapping("/entreprises/{id}")
    public String modifierEntreprise(@PathVariable Long id, @Valid @ModelAttribute("form") EntrepriseForm form,
                                     BindingResult result, Model model, RedirectAttributes redirect) {
        model.addAttribute("identifiant", id);
        if (result.hasErrors()) {
            preparerEntreprises(model);
            return "admin/entreprises";
        }
        try {
            entrepriseService.modifier(id, form);
            redirect.addFlashAttribute("succes", "Entreprise mise à jour.");
            return "redirect:/admin/entreprises";
        } catch (RegleMetierException ex) {
            result.reject("metier", ex.getMessage());
            preparerEntreprises(model);
            return "admin/entreprises";
        }
    }

    @PostMapping("/entreprises/{id}/supprimer")
    public String supprimerEntreprise(@PathVariable Long id, RedirectAttributes redirect) {
        return supprimer(() -> entrepriseService.supprimer(id), "Entreprise supprimée.", redirect, "/admin/entreprises");
    }

    @GetMapping("/stages")
    public String stages(Model model) {
        preparerStages(model);
        return "admin/stages";
    }

    @PostMapping("/stages")
    public String creerStage(@Valid @ModelAttribute("form") StageForm form, BindingResult result, Model model) {
        if (result.hasErrors()) {
            preparerStages(model);
            return "admin/stages";
        }
        try {
            Stage stage = stageService.creer(form);
            model.addAttribute("succes", "Stage créé. Les cinq étapes de suivi ont été ouvertes.");
            model.addAttribute("form", new StageForm());
            preparerStages(model);
            model.addAttribute("stageCree", stage.getId());
            return "admin/stages";
        } catch (RegleMetierException ex) {
            result.reject("metier", ex.getMessage());
            preparerStages(model);
            return "admin/stages";
        }
    }

    @GetMapping("/stages/{id}")
    public String detailStage(@PathVariable Long id, Model model) {
        Stage stage = stageService.trouver(id);
        if (!model.containsAttribute("form")) {
            model.addAttribute("form", versFormulaire(stage));
        }
        model.addAttribute("stage", stage);
        model.addAttribute("enseignants", enseignantService.lister());
        model.addAttribute("entreprises", entrepriseService.lister());
        model.addAttribute("statuts", StatutStage.values());
        return "admin/stage";
    }

    @PostMapping("/stages/{id}")
    public String modifierStage(@PathVariable Long id, @Valid @ModelAttribute("form") StageForm form,
                                BindingResult result, Model model, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            model.addAttribute("stage", stageService.trouver(id));
            model.addAttribute("enseignants", enseignantService.lister());
            model.addAttribute("entreprises", entrepriseService.lister());
            model.addAttribute("statuts", StatutStage.values());
            return "admin/stage";
        }
        try {
            stageService.modifier(id, form);
            redirect.addFlashAttribute("succes", "Stage mis à jour.");
            return "redirect:/admin/stages/" + id;
        } catch (RegleMetierException ex) {
            result.reject("metier", ex.getMessage());
            model.addAttribute("stage", stageService.trouver(id));
            model.addAttribute("enseignants", enseignantService.lister());
            model.addAttribute("entreprises", entrepriseService.lister());
            model.addAttribute("statuts", StatutStage.values());
            return "admin/stage";
        }
    }

    @PostMapping("/stages/{id}/supprimer")
    public String supprimerStage(@PathVariable Long id, RedirectAttributes redirect) {
        return supprimer(() -> stageService.supprimer(id), "Stage supprimé.", redirect, "/admin/stages");
    }

    private void preparerEtudiants(Model model) {
        model.addAttribute("etudiants", etudiantService.lister());
        if (!model.containsAttribute("form")) {
            model.addAttribute("form", new EtudiantForm());
        }
    }

    private void preparerEnseignants(Model model) {
        model.addAttribute("enseignants", enseignantService.lister());
        if (!model.containsAttribute("form")) {
            model.addAttribute("form", new EnseignantForm());
        }
    }

    private void preparerEntreprises(Model model) {
        model.addAttribute("entreprises", entrepriseService.lister());
        if (!model.containsAttribute("form")) {
            model.addAttribute("form", new EntrepriseForm());
        }
    }

    private void preparerStages(Model model) {
        model.addAttribute("stages", stageService.lister());
        model.addAttribute("etudiants", etudiantService.sansStage());
        model.addAttribute("enseignants", enseignantService.lister());
        model.addAttribute("entreprises", entrepriseService.lister());
        model.addAttribute("statuts", StatutStage.values());
        if (!model.containsAttribute("form")) {
            model.addAttribute("form", new StageForm());
        }
    }

    private String supprimer(Runnable action, String succes, RedirectAttributes redirect, String cible) {
        try {
            action.run();
            redirect.addFlashAttribute("succes", succes);
        } catch (RegleMetierException ex) {
            redirect.addFlashAttribute("erreur", ex.getMessage());
        }
        return "redirect:" + cible;
    }

    private String messageCompte(String debut, String matricule, boolean genere, String motDePasse) {
        if (genere) {
            return debut + ". Identifiant : " + matricule.trim() + " — mot de passe initial : " + motDePasse + ".";
        }
        return debut + ". Identifiant : " + matricule.trim() + ".";
    }

    private EtudiantForm versFormulaire(Etudiant etudiant) {
        EtudiantForm form = new EtudiantForm();
        form.setMatricule(etudiant.getMatricule());
        form.setNom(etudiant.getNom());
        form.setPrenom(etudiant.getPrenom());
        form.setEmail(etudiant.getEmail());
        form.setFiliere(etudiant.getFiliere());
        form.setNiveau(etudiant.getNiveau());
        form.setTelephone(etudiant.getTelephone());
        return form;
    }

    private EnseignantForm versFormulaire(Enseignant enseignant) {
        EnseignantForm form = new EnseignantForm();
        form.setMatricule(enseignant.getMatricule());
        form.setNom(enseignant.getNom());
        form.setPrenom(enseignant.getPrenom());
        form.setEmail(enseignant.getEmail());
        form.setSpecialite(enseignant.getSpecialite());
        form.setGrade(enseignant.getGrade());
        form.setTelephone(enseignant.getTelephone());
        return form;
    }

    private EntrepriseForm versFormulaire(Entreprise entreprise) {
        EntrepriseForm form = new EntrepriseForm();
        form.setNom(entreprise.getNom());
        form.setSecteur(entreprise.getSecteur());
        form.setAdresse(entreprise.getAdresse());
        form.setVille(entreprise.getVille());
        form.setTelephone(entreprise.getTelephone());
        form.setEmail(entreprise.getEmail());
        form.setNomTuteur(entreprise.getNomTuteur());
        return form;
    }

    private StageForm versFormulaire(Stage stage) {
        StageForm form = new StageForm();
        form.setEtudiantId(stage.getEtudiant().getId());
        form.setEnseignantId(stage.getEnseignant() == null ? null : stage.getEnseignant().getId());
        form.setEntrepriseId(stage.getEntreprise().getId());
        form.setSujet(stage.getSujet());
        form.setDescription(stage.getDescription());
        form.setDateDebut(stage.getDateDebut());
        form.setDateFin(stage.getDateFin());
        form.setStatut(stage.getStatut());
        return form;
    }
}

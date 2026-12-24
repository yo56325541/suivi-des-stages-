package com.iit.gestionstages.web;

import com.iit.gestionstages.dto.DecisionEtapeForm;
import com.iit.gestionstages.dto.ObservationForm;
import com.iit.gestionstages.dto.ReunionForm;
import com.iit.gestionstages.entity.StatutEtape;
import com.iit.gestionstages.exception.RegleMetierException;
import com.iit.gestionstages.service.SecuriteService;
import com.iit.gestionstages.service.StageService;
import com.iit.gestionstages.service.SuiviService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/enseignant")
public class EnseignantController {

    private final SecuriteService securiteService;
    private final StageService stageService;
    private final SuiviService suiviService;

    public EnseignantController(SecuriteService securiteService, StageService stageService, SuiviService suiviService) {
        this.securiteService = securiteService;
        this.stageService = stageService;
        this.suiviService = suiviService;
    }

    @GetMapping
    public String tableau(Model model) {
        var enseignant = securiteService.enseignantCourant();
        model.addAttribute("enseignant", enseignant);
        model.addAttribute("stages", stageService.listerParEnseignant(enseignant.getId()));
        return "enseignant/dashboard";
    }

    @GetMapping("/stages/{id}")
    public String stage(@PathVariable Long id, Model model) {
        preparer(id, model);
        return "enseignant/stage";
    }

    @PostMapping("/stages/{id}/reunions")
    public String reunion(@PathVariable Long id, @Valid @ModelAttribute("reunionForm") ReunionForm form,
                          BindingResult result, Model model, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            preparer(id, model);
            return "enseignant/stage";
        }
        try {
            suiviService.planifier(id, form);
            redirect.addFlashAttribute("succes", "Réunion de suivi enregistrée.");
        } catch (RegleMetierException ex) {
            result.reject("metier", ex.getMessage());
            preparer(id, model);
            return "enseignant/stage";
        }
        return "redirect:/enseignant/stages/" + id;
    }

    @PostMapping("/stages/{id}/observations")
    public String observation(@PathVariable Long id, @Valid @ModelAttribute("observationForm") ObservationForm form,
                              BindingResult result, Model model, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            preparer(id, model);
            return "enseignant/stage";
        }
        try {
            suiviService.commenter(id, form);
            redirect.addFlashAttribute("succes", "Observation enregistrée.");
        } catch (RegleMetierException ex) {
            result.reject("metier", ex.getMessage());
            preparer(id, model);
            return "enseignant/stage";
        }
        return "redirect:/enseignant/stages/" + id;
    }

    @PostMapping("/etapes/{id}/decision")
    public String decision(@PathVariable Long id, @Valid @ModelAttribute("decision") DecisionEtapeForm form,
                           BindingResult result, RedirectAttributes redirect) {
        Long stageId = suiviService.trouverEtape(id).getStage().getId();
        if (result.hasErrors()) {
            redirect.addFlashAttribute("erreur", "Indiquez une décision pour l'étape.");
            return "redirect:/enseignant/stages/" + stageId;
        }
        try {
            var etape = suiviService.decider(id, form);
            redirect.addFlashAttribute("succes", "Étape « " + etape.getLibelle() + " » : " + etape.getStatut().getLibelle() + ".");
            return "redirect:/enseignant/stages/" + etape.getStage().getId();
        } catch (RegleMetierException ex) {
            redirect.addFlashAttribute("erreur", ex.getMessage());
            return "redirect:/enseignant/stages/" + stageId;
        }
    }

    @PostMapping("/stages/{id}/cloturer")
    public String cloturer(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            suiviService.cloturer(id);
            redirect.addFlashAttribute("succes", "Stage validé.");
        } catch (RegleMetierException ex) {
            redirect.addFlashAttribute("erreur", ex.getMessage());
        }
        return "redirect:/enseignant/stages/" + id;
    }

    private void preparer(Long id, Model model) {
        var stage = suiviService.trouverPourEncadrant(id);
        model.addAttribute("stage", stage);
        model.addAttribute("decisions", new StatutEtape[]{StatutEtape.VALIDEE, StatutEtape.A_REPRENDRE});
        if (!model.containsAttribute("reunionForm")) {
            model.addAttribute("reunionForm", new ReunionForm());
        }
        if (!model.containsAttribute("observationForm")) {
            model.addAttribute("observationForm", new ObservationForm());
        }
    }
}

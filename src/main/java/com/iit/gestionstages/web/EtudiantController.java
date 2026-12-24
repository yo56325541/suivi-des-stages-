package com.iit.gestionstages.web;

import com.iit.gestionstages.dto.AvancementForm;
import com.iit.gestionstages.dto.LivrableForm;
import com.iit.gestionstages.exception.RegleMetierException;
import com.iit.gestionstages.service.ObservationService;
import com.iit.gestionstages.service.SuiviService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/etudiant")
public class EtudiantController {

    private final SuiviService suiviService;
    private final ObservationService observationService;

    public EtudiantController(SuiviService suiviService, ObservationService observationService) {
        this.suiviService = suiviService;
        this.observationService = observationService;
    }

    @GetMapping
    public String monStage(Model model) {
        preparer(model);
        return "etudiant/stage";
    }

    @PostMapping("/avancements")
    public String avancement(@Valid @ModelAttribute("avancementForm") AvancementForm form, BindingResult result,
                             Model model, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            preparer(model);
            return "etudiant/stage";
        }
        try {
            suiviService.declarerAvancement(form);
            redirect.addFlashAttribute("succes", form.isSoumettre()
                    ? "Avancement déclaré et étape soumise à validation."
                    : "Avancement déclaré.");
        } catch (RegleMetierException ex) {
            result.reject("metier", ex.getMessage());
            preparer(model);
            return "etudiant/stage";
        }
        return "redirect:/etudiant";
    }

    @PostMapping("/livrables")
    public String livrable(@Valid @ModelAttribute("livrableForm") LivrableForm form, BindingResult result,
                           Model model, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            preparer(model);
            return "etudiant/stage";
        }
        try {
            suiviService.deposerLivrable(form);
            redirect.addFlashAttribute("succes", "Livrable déposé.");
        } catch (RegleMetierException ex) {
            result.reject("metier", ex.getMessage());
            preparer(model);
            return "etudiant/stage";
        }
        return "redirect:/etudiant";
    }

    private void preparer(Model model) {
        model.addAttribute("stage", suiviService.trouverPourEtudiantCourant());
        model.addAttribute("derniereObservation", observationService.visibles().stream().findFirst().orElse(null));
        if (!model.containsAttribute("avancementForm")) {
            model.addAttribute("avancementForm", new AvancementForm());
        }
        if (!model.containsAttribute("livrableForm")) {
            model.addAttribute("livrableForm", new LivrableForm());
        }
    }
}

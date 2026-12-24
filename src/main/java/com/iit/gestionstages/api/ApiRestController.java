package com.iit.gestionstages.api;

import com.iit.gestionstages.dto.AvancementForm;
import com.iit.gestionstages.dto.DecisionEtapeForm;
import com.iit.gestionstages.dto.Dtos;
import com.iit.gestionstages.dto.EnseignantForm;
import com.iit.gestionstages.dto.EntrepriseForm;
import com.iit.gestionstages.dto.EtudiantForm;
import com.iit.gestionstages.dto.LivrableForm;
import com.iit.gestionstages.dto.ObservationForm;
import com.iit.gestionstages.dto.ReunionForm;
import com.iit.gestionstages.dto.StageForm;
import com.iit.gestionstages.service.EnseignantService;
import com.iit.gestionstages.service.EntrepriseService;
import com.iit.gestionstages.service.EtudiantService;
import com.iit.gestionstages.service.Presentateur;
import com.iit.gestionstages.service.StageService;
import com.iit.gestionstages.service.SuiviService;
import com.iit.gestionstages.service.TableauService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class ApiRestController {

    private final TableauService tableauService;
    private final EtudiantService etudiantService;
    private final EnseignantService enseignantService;
    private final EntrepriseService entrepriseService;
    private final StageService stageService;
    private final SuiviService suiviService;
    private final Presentateur presentateur;

    public ApiRestController(TableauService tableauService,
                             EtudiantService etudiantService,
                             EnseignantService enseignantService,
                             EntrepriseService entrepriseService,
                             StageService stageService,
                             SuiviService suiviService,
                             Presentateur presentateur) {
        this.tableauService = tableauService;
        this.etudiantService = etudiantService;
        this.enseignantService = enseignantService;
        this.entrepriseService = entrepriseService;
        this.stageService = stageService;
        this.suiviService = suiviService;
        this.presentateur = presentateur;
    }

    @GetMapping("/tableau")
    public Dtos.TableauDto tableau() {
        return tableauService.construire();
    }

    @PostMapping("/etudiants")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public Dtos.EtudiantDto creerEtudiant(@Valid @RequestBody EtudiantForm form) {
        return presentateur.etudiant(etudiantService.creer(form));
    }

    @PutMapping("/etudiants/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Dtos.EtudiantDto modifierEtudiant(@PathVariable Long id, @Valid @RequestBody EtudiantForm form) {
        return presentateur.etudiant(etudiantService.modifier(id, form));
    }

    @DeleteMapping("/etudiants/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void supprimerEtudiant(@PathVariable Long id) {
        etudiantService.supprimer(id);
    }

    @PostMapping("/enseignants")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public Dtos.EnseignantDto creerEnseignant(@Valid @RequestBody EnseignantForm form) {
        return presentateur.enseignant(enseignantService.creer(form));
    }

    @PutMapping("/enseignants/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Dtos.EnseignantDto modifierEnseignant(@PathVariable Long id, @Valid @RequestBody EnseignantForm form) {
        return presentateur.enseignant(enseignantService.modifier(id, form));
    }

    @DeleteMapping("/enseignants/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void supprimerEnseignant(@PathVariable Long id) {
        enseignantService.supprimer(id);
    }

    @PostMapping("/entreprises")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public Dtos.EntrepriseDto creerEntreprise(@Valid @RequestBody EntrepriseForm form) {
        return presentateur.entreprise(entrepriseService.creer(form));
    }

    @PutMapping("/entreprises/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Dtos.EntrepriseDto modifierEntreprise(@PathVariable Long id, @Valid @RequestBody EntrepriseForm form) {
        return presentateur.entreprise(entrepriseService.modifier(id, form));
    }

    @DeleteMapping("/entreprises/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void supprimerEntreprise(@PathVariable Long id) {
        entrepriseService.supprimer(id);
    }

    @PostMapping("/stages")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public Dtos.StageDto creerStage(@Valid @RequestBody StageForm form) {
        return presentateur.stage(stageService.creer(form));
    }

    @PutMapping("/stages/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Dtos.StageDto modifierStage(@PathVariable Long id, @Valid @RequestBody StageForm form) {
        return presentateur.stage(stageService.modifier(id, form));
    }

    @DeleteMapping("/stages/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void supprimerStage(@PathVariable Long id) {
        stageService.supprimer(id);
    }

    @GetMapping("/stages/{id}")
    public Dtos.StageDto stage(@PathVariable Long id) {
        return presentateur.stage(stageService.trouverVisible(id));
    }

    @PostMapping("/stages/{id}/reunions")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ENSEIGNANT')")
    public Map<String, Long> reunion(@PathVariable Long id, @Valid @RequestBody ReunionForm form) {
        return Map.of("id", suiviService.planifier(id, form).getId());
    }

    @PostMapping("/stages/{id}/observations")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ENSEIGNANT')")
    public Map<String, Long> observation(@PathVariable Long id, @Valid @RequestBody ObservationForm form) {
        return Map.of("id", suiviService.commenter(id, form).getId());
    }

    @PostMapping("/etapes/{id}/decision")
    @PreAuthorize("hasRole('ENSEIGNANT')")
    public Dtos.EtapeDto decision(@PathVariable Long id, @Valid @RequestBody DecisionEtapeForm form) {
        return presentateur.etape(suiviService.decider(id, form));
    }

    @PostMapping("/stages/{id}/cloture")
    @PreAuthorize("hasRole('ENSEIGNANT')")
    public Dtos.StageDto cloture(@PathVariable Long id) {
        return presentateur.stage(suiviService.cloturer(id));
    }

    @PostMapping("/avancements")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ETUDIANT')")
    public Map<String, String> avancement(@Valid @RequestBody AvancementForm form) {
        suiviService.declarerAvancement(form);
        return Map.of("message", "Avancement enregistré.");
    }

    @PostMapping("/livrables")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ETUDIANT')")
    public Map<String, String> livrable(@Valid @RequestBody LivrableForm form) {
        suiviService.deposerLivrable(form);
        return Map.of("message", "Livrable déposé.");
    }
}

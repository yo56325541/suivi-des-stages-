package com.iit.gestionstages.web;

import com.iit.gestionstages.dto.MotDePasseForm;
import com.iit.gestionstages.entity.ReunionSuivi;
import com.iit.gestionstages.entity.Role;
import com.iit.gestionstages.entity.Utilisateur;
import com.iit.gestionstages.exception.RegleMetierException;
import com.iit.gestionstages.service.NotificationService;
import com.iit.gestionstages.service.ObservationService;
import com.iit.gestionstages.service.PhotoService;
import com.iit.gestionstages.service.ProfilService;
import com.iit.gestionstages.service.ReunionService;
import com.iit.gestionstages.service.SecuriteService;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Pages communes aux trois rôles : réunions, observations, profil et notifications. */
@Controller
public class CompteController {

    private final ReunionService reunionService;
    private final ObservationService observationService;
    private final ProfilService profilService;
    private final SecuriteService securiteService;
    private final PhotoService photoService;
    private final NotificationService notificationService;

    public CompteController(ReunionService reunionService, ObservationService observationService,
                            ProfilService profilService, SecuriteService securiteService,
                            PhotoService photoService, NotificationService notificationService) {
        this.reunionService = reunionService;
        this.observationService = observationService;
        this.profilService = profilService;
        this.securiteService = securiteService;
        this.photoService = photoService;
        this.notificationService = notificationService;
    }

    @GetMapping("/reunions")
    public String reunions(Model model) {
        LocalDateTime maintenant = LocalDateTime.now();
        List<ReunionSuivi> reunions = reunionService.visibles();
        List<ReunionSuivi> passees = new ArrayList<>(
                reunions.stream().filter(reunion -> reunion.getDateReunion().isBefore(maintenant)).toList());
        Collections.reverse(passees);
        model.addAttribute("aVenir", reunions.stream().filter(reunion -> !reunion.getDateReunion().isBefore(maintenant)).toList());
        model.addAttribute("passees", passees);
        model.addAttribute("baseDossier", baseDossier());
        return "reunions";
    }

    @GetMapping("/observations")
    public String observations(Model model) {
        model.addAttribute("observations", observationService.visibles());
        model.addAttribute("baseDossier", baseDossier());
        return "observations";
    }

    private String baseDossier() {
        return switch (securiteService.courant().getRole()) {
            case ADMIN -> "/admin/stages/";
            case ENSEIGNANT -> "/enseignant/stages/";
            case ETUDIANT -> "";
        };
    }

    @GetMapping("/profil")
    public String profil(Model model) {
        model.addAttribute("form", new MotDePasseForm());
        preparerProfil(model);
        return "profil";
    }

    @PostMapping("/profil/mot-de-passe")
    public String changerMotDePasse(@Valid @ModelAttribute("form") MotDePasseForm form, BindingResult result,
                                    Model model, RedirectAttributes redirect) {
        if (!result.hasErrors()) {
            try {
                profilService.changerMotDePasse(form);
                redirect.addFlashAttribute("succes", "Mot de passe modifié.");
                return "redirect:/profil";
            } catch (RegleMetierException ex) {
                result.reject("metier", ex.getMessage());
            }
        }
        preparerProfil(model);
        return "profil";
    }

    @GetMapping("/profil/photo")
    public ResponseEntity<byte[]> photo() {
        return photoService.lire()
                .map(image -> ResponseEntity.ok()
                        .contentType(MediaType.IMAGE_JPEG)
                        .cacheControl(CacheControl.maxAge(Duration.ofDays(30)).cachePrivate())
                        .body(image))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping("/profil/photo")
    public String changerPhoto(@RequestParam("photo") MultipartFile fichier, RedirectAttributes redirect) throws IOException {
        try {
            photoService.enregistrer(fichier.getBytes());
            redirect.addFlashAttribute("succes", "Photo de profil enregistrée.");
        } catch (RegleMetierException ex) {
            redirect.addFlashAttribute("erreur", ex.getMessage());
        }
        return "redirect:/profil";
    }

    @PostMapping("/profil/photo/supprimer")
    public String supprimerPhoto(RedirectAttributes redirect) {
        photoService.supprimer();
        redirect.addFlashAttribute("succes", "Photo de profil retirée.");
        return "redirect:/profil";
    }

    @GetMapping("/notifications")
    public String notifications(Model model) {
        model.addAttribute("liste", notificationService.dernieres(securiteService.courant(), 50));
        return "notifications";
    }

    @PostMapping("/notifications/lues")
    @ResponseBody
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void marquerLues() {
        notificationService.marquerLues(securiteService.courant());
    }

    private void preparerProfil(Model model) {
        Utilisateur utilisateur = securiteService.courant();
        model.addAttribute("utilisateur", utilisateur);
        if (utilisateur.getRole() == Role.ETUDIANT) {
            model.addAttribute("etudiant", securiteService.etudiantCourant());
        } else if (utilisateur.getRole() == Role.ENSEIGNANT) {
            model.addAttribute("enseignant", securiteService.enseignantCourant());
        }
    }
}

package com.iit.gestionstages.web;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class AccueilController {

    @GetMapping("/")
    public String accueil() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() || authentication instanceof AnonymousAuthenticationToken) {
            return "redirect:/login";
        }
        if (aLeRole(authentication, "ROLE_ADMIN")) {
            return "redirect:/admin";
        }
        if (aLeRole(authentication, "ROLE_ENSEIGNANT")) {
            return "redirect:/enseignant";
        }
        return "redirect:/etudiant";
    }

    @GetMapping("/login")
    public String login() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.isAuthenticated() && !(authentication instanceof AnonymousAuthenticationToken)) {
            return "redirect:/";
        }
        return "login";
    }

    @GetMapping("/acces-refuse")
    public String accesRefuse(Model model) {
        if (!model.containsAttribute("message")) {
            model.addAttribute("message", "Vous n'avez pas le droit d'accéder à cette page.");
        }
        return "acces-refuse";
    }

    private boolean aLeRole(Authentication authentication, String role) {
        return authentication.getAuthorities().stream().anyMatch(authority -> authority.getAuthority().equals(role));
    }
}

package com.iit.gestionstages.exception;

import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

@ControllerAdvice(basePackages = "com.iit.gestionstages.web")
public class WebExceptionHandler {

    @ExceptionHandler(IntrouvableException.class)
    public String introuvable(IntrouvableException ex, Model model) {
        model.addAttribute("message", ex.getMessage());
        return "erreur";
    }

    @ExceptionHandler(AccesRefuseException.class)
    public String acces(AccesRefuseException ex, Model model) {
        model.addAttribute("message", ex.getMessage());
        return "acces-refuse";
    }

    @ExceptionHandler(RegleMetierException.class)
    public String regle(RegleMetierException ex, Model model) {
        model.addAttribute("message", ex.getMessage());
        return "erreur";
    }
}

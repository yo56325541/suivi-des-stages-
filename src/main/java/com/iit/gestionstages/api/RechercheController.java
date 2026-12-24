package com.iit.gestionstages.api;

import com.iit.gestionstages.service.RechercheService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class RechercheController {

    private final RechercheService rechercheService;

    public RechercheController(RechercheService rechercheService) {
        this.rechercheService = rechercheService;
    }

    @GetMapping("/api/recherche")
    public List<RechercheService.Resultat> chercher(@RequestParam(defaultValue = "") String q) {
        return rechercheService.chercher(q);
    }
}

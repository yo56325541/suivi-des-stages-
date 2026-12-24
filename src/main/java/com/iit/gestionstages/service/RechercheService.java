package com.iit.gestionstages.service;

import com.iit.gestionstages.entity.Role;
import com.iit.gestionstages.entity.Stage;
import com.iit.gestionstages.entity.Utilisateur;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/** Recherche sans tenir compte des accents ni des majuscules, limitée à ce que l'utilisateur peut voir. */
@Service
@Transactional(readOnly = true)
public class RechercheService {

    private static final int MAX_PAR_TYPE = 5;

    private final SecuriteService securiteService;
    private final EtudiantService etudiantService;
    private final EnseignantService enseignantService;
    private final EntrepriseService entrepriseService;
    private final StageService stageService;

    public RechercheService(SecuriteService securiteService, EtudiantService etudiantService,
                            EnseignantService enseignantService, EntrepriseService entrepriseService,
                            StageService stageService) {
        this.securiteService = securiteService;
        this.etudiantService = etudiantService;
        this.enseignantService = enseignantService;
        this.entrepriseService = entrepriseService;
        this.stageService = stageService;
    }

    public record Resultat(String type, String titre, String detail, String url) {
    }

    public List<Resultat> chercher(String texte) {
        String[] mots = normaliser(texte).trim().split("\\s+");
        if (String.join("", mots).length() < 2) {
            return List.of();
        }
        Utilisateur utilisateur = securiteService.courant();
        List<Resultat> resultats = new ArrayList<>();
        if (utilisateur.getRole() == Role.ADMIN) {
            ajouter(resultats, etudiantService.lister().stream()
                    .filter(e -> contient(mots, e.getNomComplet(), e.getMatricule(), e.getEmail(), e.getFiliere()))
                    .map(e -> new Resultat("Étudiant", e.getNomComplet(), e.getMatricule() + " · " + e.getFiliere(),
                            "/admin/etudiants/" + e.getId())));
            ajouter(resultats, enseignantService.lister().stream()
                    .filter(e -> contient(mots, e.getNomComplet(), e.getMatricule(), e.getEmail(), e.getSpecialite()))
                    .map(e -> new Resultat("Enseignant", e.getNomComplet(), e.getMatricule() + " · " + e.getSpecialite(),
                            "/admin/enseignants/" + e.getId())));
            ajouter(resultats, entrepriseService.lister().stream()
                    .filter(e -> contient(mots, e.getNom(), e.getVille(), e.getSecteur(), e.getNomTuteur()))
                    .map(e -> new Resultat("Entreprise", e.getNom(), e.getVille() + " · " + e.getSecteur(),
                            "/admin/entreprises/" + e.getId())));
        }
        ajouter(resultats, stagesVisibles(utilisateur).stream()
                .filter(s -> contient(mots, s.getSujet(), s.getEtudiant().getNomComplet(), s.getEtudiant().getMatricule(),
                        s.getEntreprise().getNom(), s.getEnseignant() == null ? null : s.getEnseignant().getNomComplet()))
                .map(s -> new Resultat("Stage", s.getSujet(), s.getEtudiant().getNomComplet() + " · " + s.getEntreprise().getNom(),
                        NotificationService.urlStage(utilisateur.getRole(), s.getId()))));
        return resultats;
    }

    private List<Stage> stagesVisibles(Utilisateur utilisateur) {
        return switch (utilisateur.getRole()) {
            case ADMIN -> stageService.lister();
            case ENSEIGNANT -> stageService.listerParEnseignant(securiteService.enseignantCourant().getId());
            case ETUDIANT -> Stream.ofNullable(stageService.stageDeLEtudiant(securiteService.etudiantCourant().getId())).toList();
        };
    }

    private void ajouter(List<Resultat> resultats, Stream<Resultat> trouves) {
        trouves.limit(MAX_PAR_TYPE).forEach(resultats::add);
    }

    private boolean contient(String[] mots, String... champs) {
        StringBuilder texte = new StringBuilder();
        for (String champ : champs) {
            if (champ != null) {
                texte.append(normaliser(champ)).append(' ');
            }
        }
        return Arrays.stream(mots).allMatch(mot -> texte.indexOf(mot) >= 0);
    }

    private static String normaliser(String texte) {
        return Normalizer.normalize(texte, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.FRENCH);
    }
}

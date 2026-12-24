package com.iit.gestionstages.service;

import com.iit.gestionstages.entity.EtapeStage;
import com.iit.gestionstages.entity.Etudiant;
import com.iit.gestionstages.entity.Role;
import com.iit.gestionstages.entity.Stage;
import com.iit.gestionstages.entity.StatutEtape;
import com.iit.gestionstages.entity.StatutStage;
import com.iit.gestionstages.repository.AvancementRepository;
import com.iit.gestionstages.repository.EtapeStageRepository;
import com.iit.gestionstages.repository.EtudiantRepository;
import com.iit.gestionstages.repository.LivrableRepository;
import com.iit.gestionstages.repository.ObservationRepository;
import com.iit.gestionstages.repository.ReunionSuiviRepository;
import com.iit.gestionstages.repository.StageRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Données des graphiques et du fil d'activité du tableau de bord administrateur. */
@Service
@Transactional(readOnly = true)
public class TableauBordService {

    private static final int MAX_FILIERES = 4;
    private static final int MAX_ACTIVITES = 5;
    private static final DateTimeFormatter MOIS = DateTimeFormatter.ofPattern("MMM yy", Locale.FRENCH);
    private static final DateTimeFormatter JOUR = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter JOUR_HEURE = DateTimeFormatter.ofPattern("dd/MM 'à' HH:mm");

    private final EtudiantRepository etudiantRepository;
    private final StageRepository stageRepository;
    private final EtapeStageRepository etapeStageRepository;
    private final ObservationRepository observationRepository;
    private final LivrableRepository livrableRepository;
    private final ReunionSuiviRepository reunionSuiviRepository;
    private final AvancementRepository avancementRepository;

    public TableauBordService(EtudiantRepository etudiantRepository,
                              StageRepository stageRepository,
                              EtapeStageRepository etapeStageRepository,
                              ObservationRepository observationRepository,
                              LivrableRepository livrableRepository,
                              ReunionSuiviRepository reunionSuiviRepository,
                              AvancementRepository avancementRepository) {
        this.etudiantRepository = etudiantRepository;
        this.stageRepository = stageRepository;
        this.etapeStageRepository = etapeStageRepository;
        this.observationRepository = observationRepository;
        this.livrableRepository = livrableRepository;
        this.reunionSuiviRepository = reunionSuiviRepository;
        this.avancementRepository = avancementRepository;
    }

    public record MoisActivite(String libelle, long stagesDemarres, long etapesValidees) {
    }

    public record PartFiliere(String filiere, long nombre, long pourcentage) {
    }

    public record Activite(String type, String titre, String detail, LocalDateTime date, String quand, String url) {
    }

    /** Une barre horizontale : la largeur est un pourcentage de 0 à 100. */
    public record Barre(String libelle, String valeur, long largeur) {
    }

    public record GroupeBarres(String titre, List<Barre> barres) {
    }

    /** Stages démarrés et étapes validées, mois par mois, jusqu'au mois courant. */
    public List<MoisActivite> evolution(int nombreMois) {
        YearMonth courant = YearMonth.now();
        YearMonth premier = courant.minusMonths(nombreMois - 1L);
        Map<YearMonth, Long> stages = stageRepository.findAll().stream()
                .collect(Collectors.groupingBy(stage -> YearMonth.from(stage.getDateDebut()), Collectors.counting()));
        Map<YearMonth, Long> etapes = etapeStageRepository
                .findByStatutAndDateValidationGreaterThanEqual(StatutEtape.VALIDEE, premier.atDay(1)).stream()
                .collect(Collectors.groupingBy(etape -> YearMonth.from(etape.getDateValidation()), Collectors.counting()));
        List<MoisActivite> resultat = new ArrayList<>();
        for (YearMonth mois = premier; !mois.isAfter(courant); mois = mois.plusMonths(1)) {
            resultat.add(new MoisActivite(mois.format(MOIS), stages.getOrDefault(mois, 0L), etapes.getOrDefault(mois, 0L)));
        }
        return resultat;
    }

    /** Étudiants par filière ; au-delà de quatre filières, le reste est regroupé dans « Autres ». */
    public List<PartFiliere> repartitionParFiliere() {
        List<Etudiant> etudiants = etudiantRepository.findAll();
        long total = etudiants.size();
        List<Map.Entry<String, Long>> triees = etudiants.stream()
                .collect(Collectors.groupingBy(etudiant -> etudiant.getFiliere().trim(), Collectors.counting()))
                .entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey()))
                .toList();
        List<PartFiliere> parts = new ArrayList<>();
        triees.stream().limit(MAX_FILIERES)
                .forEach(entree -> parts.add(part(entree.getKey(), entree.getValue(), total)));
        long autres = triees.stream().skip(MAX_FILIERES).mapToLong(Map.Entry::getValue).sum();
        if (autres > 0) {
            parts.add(part("Autres", autres, total));
        }
        return parts;
    }

    public List<Activite> activiteRecente() {
        LocalDateTime maintenant = LocalDateTime.now();
        List<Activite> activites = new ArrayList<>();
        observationRepository.findTop5ByOrderByDateCreationDesc().forEach(o -> activites.add(activite(
                "observation", "Nouvelle observation", "par " + o.getEnseignant().getNomComplet(),
                o.getDateCreation(), maintenant, o.getStage())));
        livrableRepository.findTop5ByOrderByDateDepotDesc().forEach(l -> activites.add(activite(
                "livrable", "Livrable déposé", "par " + l.getEtudiant().getNomComplet(),
                l.getDateDepot(), maintenant, l.getStage())));
        avancementRepository.findTop5ByOrderByDateDeclarationDesc().forEach(a -> activites.add(activite(
                "avancement", "Avancement déclaré : " + a.getPourcentage() + " %", "par " + a.getEtudiant().getNomComplet(),
                a.getDateDeclaration(), maintenant, a.getStage())));
        reunionSuiviRepository.findTop5ByOrderByDateReunionDesc().forEach(r -> activites.add(activite(
                "reunion", r.getDateReunion().isAfter(maintenant) ? "Réunion programmée" : "Réunion de suivi",
                "avec " + r.getStage().getEtudiant().getNomComplet(),
                r.getDateReunion(), maintenant, r.getStage())));
        return activites.stream()
                .sorted(Comparator.comparing(Activite::date).reversed())
                .limit(MAX_ACTIVITES)
                .toList();
    }

    public List<GroupeBarres> groupesStatistiques() {
        List<Stage> stages = stageRepository.findAll();
        Map<String, Long> parStatut = new LinkedHashMap<>();
        for (StatutStage statut : StatutStage.values()) {
            parStatut.put(statut.getLibelle(), stages.stream().filter(stage -> stage.getStatut() == statut).count());
        }
        Map<String, Long> parEntreprise = compter(stages, stage -> stage.getEntreprise().getNom());
        Map<String, Long> parEncadrant = compter(stages,
                stage -> stage.getEnseignant() == null ? "Non affecté" : stage.getEnseignant().getNomComplet());
        return List.of(
                new GroupeBarres("Stages par statut", barres(parStatut)),
                new GroupeBarres("Étapes validées", etapesValidees(stages)),
                new GroupeBarres("Stages par entreprise", barres(parEntreprise)),
                new GroupeBarres("Stages par encadrant", barres(parEncadrant)));
    }

    /** Part des stages ayant validé chaque étape, dans l'ordre du parcours. */
    private List<Barre> etapesValidees(List<Stage> stages) {
        Map<String, List<EtapeStage>> parEtape = stages.stream()
                .flatMap(stage -> stage.getEtapes().stream())
                .sorted(Comparator.comparingInt(EtapeStage::getOrdre))
                .collect(Collectors.groupingBy(EtapeStage::getLibelle, LinkedHashMap::new, Collectors.toList()));
        return parEtape.entrySet().stream().map(entree -> {
            long total = entree.getValue().size();
            long validees = entree.getValue().stream().filter(etape -> etape.getStatut() == StatutEtape.VALIDEE).count();
            return new Barre(entree.getKey(), validees + " / " + total, Math.round(validees * 100.0 / total));
        }).toList();
    }

    private Map<String, Long> compter(List<Stage> stages, Function<Stage, String> cle) {
        return stages.stream().collect(Collectors.groupingBy(cle, Collectors.counting())).entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey()))
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (a, b) -> a, LinkedHashMap::new));
    }

    private List<Barre> barres(Map<String, Long> valeurs) {
        long maximum = Math.max(1, valeurs.values().stream().mapToLong(Long::longValue).max().orElse(1));
        return valeurs.entrySet().stream()
                .map(entree -> new Barre(entree.getKey(), String.valueOf(entree.getValue()),
                        Math.round(entree.getValue() * 100.0 / maximum)))
                .toList();
    }

    private PartFiliere part(String filiere, long nombre, long total) {
        return new PartFiliere(filiere, nombre, Math.round(nombre * 100.0 / total));
    }

    private Activite activite(String type, String titre, String detail, LocalDateTime date,
                              LocalDateTime maintenant, Stage stage) {
        return new Activite(type, titre, detail, date, quand(date, maintenant),
                NotificationService.lien(Role.ADMIN, type, titre, stage.getId()));
    }

    static String quand(LocalDateTime date, LocalDateTime maintenant) {
        if (date.isAfter(maintenant)) {
            return "Le " + date.format(JOUR_HEURE);
        }
        long minutes = Duration.between(date, maintenant).toMinutes();
        if (minutes < 1) {
            return "À l’instant";
        }
        if (minutes < 60) {
            return "Il y a " + minutes + " min";
        }
        LocalDate jour = date.toLocalDate();
        if (jour.equals(maintenant.toLocalDate())) {
            return "Aujourd’hui";
        }
        if (jour.equals(maintenant.toLocalDate().minusDays(1))) {
            return "Hier";
        }
        return date.format(JOUR);
    }
}

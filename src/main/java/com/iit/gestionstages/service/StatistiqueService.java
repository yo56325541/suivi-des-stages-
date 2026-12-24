package com.iit.gestionstages.service;

import com.iit.gestionstages.dto.Dtos;
import com.iit.gestionstages.entity.Stage;
import com.iit.gestionstages.entity.StatutStage;
import com.iit.gestionstages.repository.EntrepriseRepository;
import com.iit.gestionstages.repository.EnseignantRepository;
import com.iit.gestionstages.repository.EtudiantRepository;
import com.iit.gestionstages.repository.LivrableRepository;
import com.iit.gestionstages.repository.ObservationRepository;
import com.iit.gestionstages.repository.ReunionSuiviRepository;
import com.iit.gestionstages.repository.StageRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class StatistiqueService {

    private final EtudiantRepository etudiantRepository;
    private final EnseignantRepository enseignantRepository;
    private final EntrepriseRepository entrepriseRepository;
    private final StageRepository stageRepository;
    private final ReunionSuiviRepository reunionSuiviRepository;
    private final LivrableRepository livrableRepository;
    private final ObservationRepository observationRepository;

    public StatistiqueService(EtudiantRepository etudiantRepository,
                              EnseignantRepository enseignantRepository,
                              EntrepriseRepository entrepriseRepository,
                              StageRepository stageRepository,
                              ReunionSuiviRepository reunionSuiviRepository,
                              LivrableRepository livrableRepository,
                              ObservationRepository observationRepository) {
        this.etudiantRepository = etudiantRepository;
        this.enseignantRepository = enseignantRepository;
        this.entrepriseRepository = entrepriseRepository;
        this.stageRepository = stageRepository;
        this.reunionSuiviRepository = reunionSuiviRepository;
        this.livrableRepository = livrableRepository;
        this.observationRepository = observationRepository;
    }

    public Dtos.StatistiquesDto calculer() {
        List<Stage> stages = stageRepository.findAll();
        double moyenne = stages.stream().mapToInt(Stage::getProgression).average().orElse(0);
        Map<String, Long> parStatut = new LinkedHashMap<>();
        for (StatutStage statut : StatutStage.values()) {
            parStatut.put(statut.getLibelle(), 0L);
        }
        for (Object[] ligne : stageRepository.compterParStatut()) {
            StatutStage statut = (StatutStage) ligne[0];
            parStatut.put(statut.getLibelle(), ((Number) ligne[1]).longValue());
        }
        Map<String, Long> parEntreprise = new LinkedHashMap<>();
        for (Object[] ligne : stageRepository.compterParEntreprise()) {
            parEntreprise.put((String) ligne[0], ((Number) ligne[1]).longValue());
        }
        return new Dtos.StatistiquesDto(
                etudiantRepository.count(),
                enseignantRepository.count(),
                entrepriseRepository.count(),
                stages.size(),
                stageRepository.countByStatut(StatutStage.EN_COURS),
                stageRepository.countByStatut(StatutStage.VALIDE),
                stageRepository.countByEnseignantIsNull(),
                reunionSuiviRepository.count(),
                livrableRepository.count(),
                observationRepository.count(),
                Math.round(moyenne * 10.0) / 10.0,
                parStatut,
                parEntreprise);
    }
}

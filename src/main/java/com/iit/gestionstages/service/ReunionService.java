package com.iit.gestionstages.service;

import com.iit.gestionstages.entity.ReunionSuivi;
import com.iit.gestionstages.repository.ReunionSuiviRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class ReunionService {

    private final ReunionSuiviRepository reunionSuiviRepository;
    private final SecuriteService securiteService;

    public ReunionService(ReunionSuiviRepository reunionSuiviRepository, SecuriteService securiteService) {
        this.reunionSuiviRepository = reunionSuiviRepository;
        this.securiteService = securiteService;
    }

    /** L'administrateur voit tout, l'encadrant ses stages actuels, l'étudiant son propre stage. */
    public List<ReunionSuivi> visibles() {
        return switch (securiteService.courant().getRole()) {
            case ADMIN -> reunionSuiviRepository.findAllByOrderByDateReunionAsc();
            case ENSEIGNANT -> reunionSuiviRepository
                    .findByStageEnseignantIdOrderByDateReunionAsc(securiteService.enseignantCourant().getId());
            case ETUDIANT -> reunionSuiviRepository
                    .findByStageEtudiantIdOrderByDateReunionAsc(securiteService.etudiantCourant().getId());
        };
    }
}

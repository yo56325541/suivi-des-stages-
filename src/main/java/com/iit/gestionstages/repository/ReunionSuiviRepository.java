package com.iit.gestionstages.repository;

import com.iit.gestionstages.entity.ReunionSuivi;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReunionSuiviRepository extends JpaRepository<ReunionSuivi, Long> {

    List<ReunionSuivi> findAllByOrderByDateReunionAsc();

    List<ReunionSuivi> findByStageEnseignantIdOrderByDateReunionAsc(Long enseignantId);

    List<ReunionSuivi> findByStageEtudiantIdOrderByDateReunionAsc(Long etudiantId);

    List<ReunionSuivi> findTop5ByOrderByDateReunionDesc();
}

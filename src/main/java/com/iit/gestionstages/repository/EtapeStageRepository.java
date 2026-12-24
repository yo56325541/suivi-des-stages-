package com.iit.gestionstages.repository;

import com.iit.gestionstages.entity.EtapeStage;
import com.iit.gestionstages.entity.StatutEtape;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface EtapeStageRepository extends JpaRepository<EtapeStage, Long> {

    List<EtapeStage> findByStatutAndDateValidationGreaterThanEqual(StatutEtape statut, LocalDate date);

    List<EtapeStage> findByCommentaireValidationIsNotNull();

    List<EtapeStage> findByCommentaireValidationIsNotNullAndStageEnseignantId(Long enseignantId);

    List<EtapeStage> findByCommentaireValidationIsNotNullAndStageEtudiantId(Long etudiantId);
}

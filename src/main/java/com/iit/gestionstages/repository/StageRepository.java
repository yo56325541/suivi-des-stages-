package com.iit.gestionstages.repository;

import com.iit.gestionstages.entity.Stage;
import com.iit.gestionstages.entity.StatutStage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface StageRepository extends JpaRepository<Stage, Long> {

    Optional<Stage> findByEtudiantId(Long etudiantId);

    List<Stage> findByEnseignantIdOrderByDateDebutDesc(Long enseignantId);

    List<Stage> findAllByOrderByDateDebutDesc();

    long countByStatut(StatutStage statut);

    long countByEnseignantIsNull();

    boolean existsByEtudiantId(Long etudiantId);

    boolean existsByEnseignantId(Long enseignantId);

    boolean existsByEntrepriseId(Long entrepriseId);

    @Query("select e.nom, count(s) from Stage s join s.entreprise e group by e.nom order by e.nom")
    List<Object[]> compterParEntreprise();

    @Query("select s.statut, count(s) from Stage s group by s.statut")
    List<Object[]> compterParStatut();
}

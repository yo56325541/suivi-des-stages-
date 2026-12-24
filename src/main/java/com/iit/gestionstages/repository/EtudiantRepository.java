package com.iit.gestionstages.repository;

import com.iit.gestionstages.entity.Etudiant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface EtudiantRepository extends JpaRepository<Etudiant, Long> {

    Optional<Etudiant> findByUtilisateurUsername(String username);

    boolean existsByMatricule(String matricule);

    boolean existsByEmail(String email);

    boolean existsByMatriculeAndIdNot(String matricule, Long id);

    boolean existsByEmailAndIdNot(String email, Long id);

    List<Etudiant> findAllByOrderByNomAscPrenomAsc();

    @Query("select e from Etudiant e where e.stage is null order by e.nom, e.prenom")
    List<Etudiant> findSansStage();
}

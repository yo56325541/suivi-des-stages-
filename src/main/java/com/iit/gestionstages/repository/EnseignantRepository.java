package com.iit.gestionstages.repository;

import com.iit.gestionstages.entity.Enseignant;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EnseignantRepository extends JpaRepository<Enseignant, Long> {

    Optional<Enseignant> findByUtilisateurUsername(String username);

    boolean existsByMatricule(String matricule);

    boolean existsByEmail(String email);

    boolean existsByMatriculeAndIdNot(String matricule, Long id);

    boolean existsByEmailAndIdNot(String email, Long id);

    List<Enseignant> findAllByOrderByNomAscPrenomAsc();
}

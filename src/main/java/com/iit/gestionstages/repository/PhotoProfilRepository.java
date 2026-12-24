package com.iit.gestionstages.repository;

import com.iit.gestionstages.entity.PhotoProfil;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.Optional;

public interface PhotoProfilRepository extends JpaRepository<PhotoProfil, Long> {

    /** Évite de charger l'image à chaque page. */
    @Query("select p.miseAJour from PhotoProfil p where p.id = :id")
    Optional<LocalDateTime> dateMiseAJour(Long id);
}

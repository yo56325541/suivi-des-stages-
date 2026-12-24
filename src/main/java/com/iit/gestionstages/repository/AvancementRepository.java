package com.iit.gestionstages.repository;

import com.iit.gestionstages.entity.Avancement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AvancementRepository extends JpaRepository<Avancement, Long> {

    List<Avancement> findTop5ByOrderByDateDeclarationDesc();
}

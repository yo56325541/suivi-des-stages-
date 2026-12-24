package com.iit.gestionstages.repository;

import com.iit.gestionstages.entity.Livrable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LivrableRepository extends JpaRepository<Livrable, Long> {

    List<Livrable> findTop5ByOrderByDateDepotDesc();
}

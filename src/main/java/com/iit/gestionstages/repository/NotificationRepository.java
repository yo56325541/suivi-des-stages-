package com.iit.gestionstages.repository;

import com.iit.gestionstages.entity.Notification;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findByDestinataireUsernameOrderByDateCreationDescIdDesc(String username, Limit limite);

    long countByDestinataireUsernameAndLueFalse(String username);

    Optional<Notification> findFirstByStageIdAndTitreInAndDetailOrderByDateCreationDesc(
            Long stageId, Collection<String> titres, String detail);

    void deleteByStageId(Long stageId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Notification n set n.lue = true where n.lue = false and n.destinataire.id = :utilisateurId")
    int marquerLues(Long utilisateurId);
}

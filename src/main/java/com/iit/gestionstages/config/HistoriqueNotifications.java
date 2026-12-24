package com.iit.gestionstages.config;

import com.iit.gestionstages.repository.AvancementRepository;
import com.iit.gestionstages.repository.LivrableRepository;
import com.iit.gestionstages.repository.NotificationRepository;
import com.iit.gestionstages.repository.ObservationRepository;
import com.iit.gestionstages.repository.ReunionSuiviRepository;
import com.iit.gestionstages.service.NotificationService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;

/** Reprend l'activité antérieure à l'ajout des notifications, tant qu'aucune notification n'existe. */
@Component
@Profile("!test")
public class HistoriqueNotifications implements CommandLineRunner {

    private final NotificationRepository notificationRepository;
    private final NotificationService notificationService;
    private final ObservationRepository observationRepository;
    private final LivrableRepository livrableRepository;
    private final AvancementRepository avancementRepository;
    private final ReunionSuiviRepository reunionSuiviRepository;
    private final TransactionTemplate transactions;

    public HistoriqueNotifications(NotificationRepository notificationRepository,
                                   NotificationService notificationService,
                                   ObservationRepository observationRepository,
                                   LivrableRepository livrableRepository,
                                   AvancementRepository avancementRepository,
                                   ReunionSuiviRepository reunionSuiviRepository,
                                   PlatformTransactionManager transactionManager) {
        this.notificationRepository = notificationRepository;
        this.notificationService = notificationService;
        this.observationRepository = observationRepository;
        this.livrableRepository = livrableRepository;
        this.avancementRepository = avancementRepository;
        this.reunionSuiviRepository = reunionSuiviRepository;
        this.transactions = new TransactionTemplate(transactionManager);
    }

    @Override
    public void run(String... args) {
        transactions.executeWithoutResult(status -> {
            if (notificationRepository.count() > 0) {
                return;
            }
            LocalDateTime maintenant = LocalDateTime.now();
            observationRepository.findAll().forEach(o -> notificationService.observation(o, o.getDateCreation()));
            livrableRepository.findAll().forEach(l -> notificationService.livrable(l, l.getDateDepot()));
            avancementRepository.findAll().forEach(a -> notificationService.avancement(a, a.getDateDeclaration()));
            reunionSuiviRepository.findAll().forEach(r -> notificationService.reunion(r,
                    r.getDateReunion().isBefore(maintenant) ? r.getDateReunion() : maintenant));
        });
    }
}

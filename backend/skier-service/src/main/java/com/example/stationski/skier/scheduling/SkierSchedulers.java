package com.example.stationski.skier.scheduling;

import com.example.stationski.skier.entities.Piste;
import com.example.stationski.skier.repositories.IPisteRepository;
import com.example.stationski.skier.services.ISubscriptionServices;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Tâches planifiées (Spring Scheduler, cf. étude de cas TP2). */
@Slf4j
@Component
@RequiredArgsConstructor
public class SkierSchedulers {

    private final IPisteRepository pisteRepository;
    private final ISubscriptionServices subscriptionServices;

    /** Affiche toutes les 15 s (configurable) la liste des pistes pour chaque couleur. */
    @Scheduled(fixedRateString = "${stationski.scheduler.piste-report-ms:15000}")
    @Transactional(readOnly = true)
    public void listePistesParCouleur() {
        Map<String, List<String>> byColor = pisteRepository.findAll().stream()
                .collect(Collectors.groupingBy(p -> String.valueOf(p.getColor()), TreeMap::new,
                        Collectors.mapping(Piste::getNamePiste, Collectors.toList())));
        if (byColor.isEmpty()) {
            log.info("Rapport des pistes : aucune piste enregistrée");
            return;
        }
        byColor.forEach((color, names) -> log.info("Pistes {} : {}", color, names));
    }

    /** Journalise chaque jour à 02:00 les abonnements expirés encore affectés à un skieur. */
    @Scheduled(cron = "${stationski.scheduler.expired-subscriptions-cron:0 0 2 * * *}")
    public void abonnementsExpires() {
        subscriptionServices.retrieveSubscriptions();
    }
}

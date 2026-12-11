package com.example.stationski.skier.services;

import com.example.stationski.common.BusinessException;
import com.example.stationski.common.Checks;
import com.example.stationski.skier.clients.PaymentGateway;
import com.example.stationski.skier.clients.RegistrationGateway;
import com.example.stationski.skier.entities.Piste;
import com.example.stationski.skier.entities.Skier;
import com.example.stationski.skier.entities.Subscription;
import com.example.stationski.skier.entities.TypeSubscription;
import com.example.stationski.skier.repositories.IPisteRepository;
import com.example.stationski.skier.repositories.ISkierRepository;
import com.example.stationski.skier.repositories.ISubscriptionRepository;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashSet;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Slf4j
@RequiredArgsConstructor
@Service
@Transactional(isolation = Isolation.READ_COMMITTED)
public class SkierServicesImpl implements ISkierServices {

    private static final String SKIER = "Skieur";

    private final ISkierRepository skierRepository;
    private final IPisteRepository pisteRepository;
    private final ISubscriptionRepository subscriptionRepository;
    private final ISubscriptionServices subscriptionServices;
    private final RegistrationGateway registrationGateway;
    private final PaymentGateway paymentGateway;
    private final TransactionTemplate transactionTemplate;

    @Override
    @Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
    public List<Skier> retrieveAllSkiers() {
        return skierRepository.findAll();
    }

    @Override
    public Skier addSkier(Skier skier) {
        Checks.require(skier.getNumSkier() == null, "Identifiant généré à la création");
        validate(skier);
        if (skier.getSubscription() != null) {
            Subscription sub = skier.getSubscription();
            if (sub.getNumSub() == null) {
                skier.setSubscription(subscriptionServices.addSubscription(sub));
            } else {
                sub = subscriptionServices.retrieveSubscriptionById(sub.getNumSub());
                if (skierRepository.findBySubscription(sub) != null) {
                    throw BusinessException.conflict("Abonnement déjà affecté");
                }
                skier.setSubscription(sub);
            }
        }
        skier.setPistes(new HashSet<>());
        return skierRepository.save(skier);
    }

    @Override
    public Skier assignSkierToSubscription(Long numSkier, Long numSubscription) {
        Checks.id(numSkier);
        Checks.id(numSubscription);
        Skier skier = skierRepository.lockById(numSkier).orElseThrow(() -> BusinessException.missing(SKIER));
        Subscription subscription = subscriptionRepository.lockById(numSubscription)
                .orElseThrow(() -> BusinessException.missing("Abonnement"));
        if (skierRepository.findBySubscription(subscription) != null) {
            throw BusinessException.conflict("Abonnement déjà affecté");
        }
        skier.setSubscription(subscription);
        return skierRepository.save(skier);
    }

    /**
     * Le monolithe faisait tout dans une seule transaction. Ici l'inscription est dans un autre
     * service : le skieur est d'abord VALIDÉ (commit), car registration-service doit pouvoir le lire,
     * puis l'inscription est demandée. Si elle est refusée de façon définitive (erreur métier),
     * le skieur créé est supprimé (compensation). Si le service est indisponible, le résultat est
     * incertain : on ne supprime rien et l'erreur 503 est renvoyée.
     */
    @Override
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public Skier addSkierAndAssignToCourse(Skier skier, Long numCourse) {
        Checks.id(numCourse);
        boolean newSubscription = skier.getSubscription() != null && skier.getSubscription().getNumSub() == null;
        Skier saved = transactionTemplate.execute(status -> addSkier(skier));
        try {
            registrationGateway.registerOnNextSlot(saved.getNumSkier(), numCourse);
        } catch (BusinessException refused) {
            if (refused.getStatus().is4xxClientError()) {
                log.warn("Inscription refusée : compensation, suppression du skieur id={}", saved.getNumSkier());
                transactionTemplate.executeWithoutResult(status -> {
                    skierRepository.deleteById(saved.getNumSkier());
                    if (newSubscription && saved.getSubscription() != null) {
                        subscriptionRepository.deleteById(saved.getSubscription().getNumSub());
                    }
                });
            }
            throw refused;
        }
        return saved;
    }

    @Override
    public void removeSkier(Long numSkier) {
        Skier skier = findSkier(numSkier);
        if (registrationGateway.hasRegistrations(numSkier) || paymentGateway.hasPaymentsForSkier(numSkier)) {
            throw BusinessException.conflict(
                    "Skieur ayant un historique d'inscription ou de paiement : suppression refusée");
        }
        skierRepository.delete(skier);
    }

    @Override
    @Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
    public Skier retrieveSkier(Long numSkier) {
        return findSkier(numSkier);
    }

    private Skier findSkier(Long numSkier) {
        Checks.id(numSkier);
        return skierRepository.findById(numSkier).orElseThrow(() -> BusinessException.missing(SKIER));
    }

    @Override
    public Skier assignSkierToPiste(Long numSkieur, Long numPiste) {
        Checks.id(numSkieur);
        Checks.id(numPiste);
        Skier skier = skierRepository.lockById(numSkieur).orElseThrow(() -> BusinessException.missing(SKIER));
        Piste piste = pisteRepository.findById(numPiste).orElseThrow(() -> BusinessException.missing("Piste"));
        if (skier.getPistes() == null) {
            skier.setPistes(new HashSet<>());
        }
        if (!skier.getPistes().add(piste)) {
            throw BusinessException.conflict("Skieur déjà affecté à cette piste");
        }
        return skierRepository.save(skier);
    }

    @Override
    @Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
    public List<Skier> retrieveSkiersBySubscriptionType(TypeSubscription typeSubscription) {
        Checks.require(typeSubscription != null, "Type d'abonnement requis");
        return skierRepository.findBySubscription_TypeSub(typeSubscription);
    }

    private void validate(Skier skier) {
        Checks.text(skier.getFirstName(), "Prénom");
        Checks.text(skier.getLastName(), "Nom");
        Checks.text(skier.getCity(), "Ville");
        Checks.require(skier.getDateOfBirth() != null
                && skier.getDateOfBirth().isBefore(LocalDate.now(ZoneId.systemDefault())),
                "Date de naissance passée requise");
    }

    @Override
    public Skier updateSkier(Skier input) {
        validate(input);
        Checks.id(input.getNumSkier());
        Skier current = skierRepository.lockById(input.getNumSkier())
                .orElseThrow(() -> BusinessException.missing(SKIER));
        current.setFirstName(input.getFirstName());
        current.setLastName(input.getLastName());
        current.setCity(input.getCity());
        current.setDateOfBirth(input.getDateOfBirth());
        return skierRepository.save(current);
    }

    @Override
    @Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
    public Page<Skier> search(String name, String city, int page, int size) {
        Checks.require(page >= 0 && size > 0 && size <= 100, "Pagination invalide (taille 1 à 100)");
        return skierRepository.search(name == null ? "" : name, city == null ? "" : city, PageRequest.of(page, size));
    }
}

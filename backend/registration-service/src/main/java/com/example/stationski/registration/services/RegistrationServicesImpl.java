package com.example.stationski.registration.services;

import com.example.stationski.common.BusinessException;
import com.example.stationski.common.Checks;
import com.example.stationski.registration.clients.CourseGateway;
import com.example.stationski.registration.clients.SkierGateway;
import com.example.stationski.registration.dto.RegistrationView;
import com.example.stationski.registration.dto.Requests;
import com.example.stationski.registration.dto.SkierView;
import com.example.stationski.registration.dto.SlotView;
import com.example.stationski.registration.entities.Registration;
import com.example.stationski.registration.entities.ResourceLock;
import com.example.stationski.registration.repositories.IRegistrationRepository;
import com.example.stationski.registration.repositories.ResourceLockRepository;
import java.time.LocalDateTime;
import java.time.Period;
import java.time.ZoneId;
import java.time.temporal.IsoFields;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Règles d'inscription du monolithe, avec les données des autres domaines récupérées par API :
 * skieur (skier-service), cours et créneaux (course-service).
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(isolation = Isolation.READ_COMMITTED)
public class RegistrationServicesImpl implements IRegistrationServices {

    private static final String SLOT_OPEN = "OPEN";
    private static final String SLOT_FULL = "FULL";
    private static final String SLOT_CANCELLED = "CANCELLED";

    private final IRegistrationRepository registrations;
    private final ResourceLockRepository locks;
    private final SkierGateway skierGateway;
    private final CourseGateway courseGateway;

    // ------------------------------------------------------------------ inscription

    @Override
    public RegistrationView registerSlot(Long skierId, Long slotId) {
        Checks.id(skierId);
        Checks.id(slotId);
        // Données distantes lues AVANT de prendre les verrous locaux (verrous tenus moins longtemps).
        SkierView skier = skierGateway.getSkier(skierId);
        // Sérialisation par skieur (conflits d'horaires) puis par créneau (capacité).
        lock("skier:" + skierId);
        lock("slot:" + slotId);
        SlotView slot = courseGateway.getSlot(slotId);
        return create(skier, slot);
    }

    @Override
    public RegistrationView registerOnNextSlot(Long skierId, Long courseId) {
        Checks.id(skierId);
        Checks.id(courseId);
        SlotView next = courseGateway.nextSlot(courseId);
        return registerSlot(skierId, next.getId());
    }

    private RegistrationView create(SkierView skier, SlotView slot) {
        if (!SLOT_OPEN.equals(slot.getStatus()) || !slot.getStartTime().isAfter(now())) {
            throw BusinessException.conflict("Créneau complet, annulé ou déjà commencé");
        }
        Long courseId = slot.getCourse().getNumCourse();
        checkAge(skier, slot);
        checkNoConflict(skier.getNumSkier(), courseId, slot);
        long count = registrations.countBySlotIdAndCancelledFalse(slot.getId());
        if (count >= slot.getMaxCapacity()) {
            throw BusinessException.conflict("Capacité du créneau atteinte");
        }
        Registration r = new Registration();
        r.setSkierId(skier.getNumSkier());
        r.setCourseId(courseId);
        r.setSlotId(slot.getId());
        r.setSlotStart(slot.getStartTime());
        r.setSlotEnd(slot.getEndTime());
        r.setNumWeek(isoWeek(slot.getStartTime()));
        Registration saved = registrations.save(r);
        if (count + 1 >= slot.getMaxCapacity()) {
            // Dans la même transaction : si course-service échoue, l'inscription est annulée (rollback).
            courseGateway.changeSlotStatus(slot.getId(), SLOT_FULL);
        }
        return view(saved, slot);
    }

    private void checkAge(SkierView skier, SlotView slot) {
        Checks.require(skier.getDateOfBirth() != null, "Date de naissance du skieur requise");
        int age = Period.between(skier.getDateOfBirth(), slot.getStartTime().toLocalDate()).getYears();
        String type = slot.getCourse().getTypeCourse();
        if (("COLLECTIVE_CHILDREN".equals(type) && age >= 16) || ("COLLECTIVE_ADULT".equals(type) && age < 16)) {
            throw BusinessException.conflict("Âge incompatible avec le cours (seuil : 16 ans)");
        }
    }

    private void checkNoConflict(Long skierId, Long courseId, SlotView slot) {
        for (Registration existing : registrations.findBySkierId(skierId)) {
            if (existing.isCancelled()) {
                continue;
            }
            if (existing.getSlotStart() == null) {
                // Inscription historique sans créneau : seule la semaine est connue.
                if (courseId.equals(existing.getCourseId()) && existing.getNumWeek() == isoWeek(slot.getStartTime())) {
                    throw BusinessException.conflict("Inscription historique déjà présente cette semaine (année inconnue)");
                }
                continue;
            }
            if (overlaps(existing.getSlotStart(), existing.getSlotEnd(), slot.getStartTime(), slot.getEndTime())) {
                throw BusinessException.conflict("Inscription en double ou conflit horaire du skieur");
            }
            if (courseId.equals(existing.getCourseId()) && sameIsoWeek(existing.getSlotStart(), slot.getStartTime())) {
                throw BusinessException.conflict("Skieur déjà inscrit à ce cours pendant cette semaine ISO");
            }
        }
    }

    // ------------------------------------------------------------------ annulation

    @Override
    public void cancel(Long id) {
        Checks.id(id);
        Registration initial = registrations.findById(id).orElseThrow(() -> BusinessException.missing("Inscription"));
        lock("skier:" + initial.getSkierId());
        if (initial.getSlotId() != null) {
            lock("slot:" + initial.getSlotId());
        }
        Registration r = registrations.findById(id).orElseThrow(() -> BusinessException.missing("Inscription"));
        if (r.isCancelled()) {
            return;
        }
        if (r.getSlotStart() != null && !r.getSlotStart().isAfter(now())) {
            throw BusinessException.conflict("Inscription commencée non annulable");
        }
        r.setCancelled(true);
        registrations.save(r);
        if (r.getSlotId() != null) {
            SlotView slot = courseGateway.getSlot(r.getSlotId());
            if (SLOT_FULL.equals(slot.getStatus())) {
                courseGateway.changeSlotStatus(r.getSlotId(), SLOT_OPEN);
            }
        }
    }

    /** Appelé par course-service quand un créneau est annulé : annule toutes les inscriptions liées. */
    @Override
    public void cancelAllForSlot(Long slotId) {
        Checks.id(slotId);
        lock("slot:" + slotId);
        registrations.findBySlotId(slotId).forEach(r -> r.setCancelled(true));
    }

    // ------------------------------------------------------------------ lectures

    @Override
    @Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
    public List<RegistrationView> bySkier(Long id) {
        Checks.id(id);
        skierGateway.getSkier(id);   // 404 si le skieur n'existe pas
        return enrich(registrations.findBySkierId(id));
    }

    @Override
    @Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
    public List<RegistrationView> byCourse(Long courseId) {
        Checks.id(courseId);
        return enrich(registrations.findByCourseId(courseId));
    }

    @Override
    @Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
    public long participants(Long courseId) {
        Checks.id(courseId);
        return registrations.findByCourseId(courseId).stream()
                .filter(r -> !r.isCancelled())
                .map(Registration::getSkierId)
                .distinct()
                .count();
    }

    @Override
    @Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
    public List<RegistrationView> search(LocalDateTime from, LocalDateTime to, Long courseId) {
        Checks.require(from != null && to != null && from.isBefore(to), "Période invalide");
        if (courseId != null) {
            Checks.id(courseId);
            courseGateway.requireCourse(courseId);
        }
        List<Registration> rows = registrations.findAll().stream()
                .filter(r -> r.getSlotStart() != null
                        && (courseId == null || courseId.equals(r.getCourseId()))
                        && overlaps(r.getSlotStart(), r.getSlotEnd(), from, to))
                .collect(Collectors.toList());
        return enrich(rows);
    }

    @Override
    @Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
    public List<Integer> numWeeksCourseOfInstructorBySupport(Long numInstructor, String support) {
        Checks.id(numInstructor);
        Checks.require(support != null, "Support requis");
        List<Long> courseIds = courseGateway.courseIdsOfInstructor(numInstructor, support);
        if (courseIds.isEmpty()) {
            return new ArrayList<>();
        }
        return registrations.distinctWeeks(courseIds);
    }

    // ------------------------------------------------------------------ routes historiques

    @Override
    public RegistrationView addRegistrationAndAssignToSkier(Requests.RegistrationInput input, Long numSkier) {
        Checks.require(input.getNumRegistration() == null, "Identifiant généré à la création");
        Checks.require(input.getPlanningSlot() != null, "Créneau requis ; utiliser /registration/skier/{id}/slot/{id}");
        return registerSlot(numSkier, input.getPlanningSlot().getId());
    }

    @Override
    public RegistrationView assignRegistrationToCourse(Long numRegistration, Long numCourse) {
        Checks.id(numRegistration);
        Checks.id(numCourse);
        Registration registration = registrations.findById(numRegistration)
                .orElseThrow(() -> BusinessException.missing("Inscription"));
        courseGateway.requireCourse(numCourse);
        if (registration.isCancelled()) {
            throw BusinessException.conflict("Inscription annulée");
        }
        if (numCourse.equals(registration.getCourseId())) {
            return enrich(java.util.Collections.singletonList(registration)).get(0);
        }
        throw BusinessException.conflict("Une inscription ne change pas de cours ; annuler puis réinscrire sur un créneau");
    }

    @Override
    public RegistrationView addRegistrationAndAssignToSkierAndCourse(Requests.RegistrationInput input, Long numSkier,
                                                                     Long numCourse) {
        Checks.id(numCourse);
        courseGateway.requireCourse(numCourse);
        Checks.require(input.getNumRegistration() == null, "Identifiant généré à la création");
        Checks.require(input.getPlanningSlot() != null, "Créneau requis pour toute nouvelle inscription");
        Checks.id(input.getPlanningSlot().getId());
        SlotView slot = courseGateway.getSlot(input.getPlanningSlot().getId());
        if (!numCourse.equals(slot.getCourse().getNumCourse())) {
            throw BusinessException.conflict("Créneau associé à un autre cours");
        }
        return registerSlot(numSkier, slot.getId());
    }

    // ------------------------------------------------------------------ appels internes

    @Override
    @Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
    public Long mostActiveSkier() {
        List<Object[]> rows = registrations.activityBySkier();
        return rows.isEmpty() ? null : (Long) rows.get(0)[0];
    }

    @Override
    @Transactional(readOnly = true)
    public boolean skierHasRegistrations(Long skierId) {
        return registrations.existsBySkierId(skierId);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean courseHasRegistrations(Long courseId) {
        return registrations.existsByCourseId(courseId);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean slotHasRegistrations(Long slotId) {
        return registrations.existsBySlotId(slotId);
    }

    // ------------------------------------------------------------------ utilitaires

    /** Prend le verrou de la ressource, en le créant au premier usage (insertion concurrente tolérée). */
    private void lock(String name) {
        if (locks.lockByName(name).isPresent()) {
            return;
        }
        try {
            locks.saveAndFlush(new ResourceLock(name));
        } catch (DataIntegrityViolationException alreadyCreated) {
            log.debug("Verrou {} créé en parallèle", name);
        }
        locks.lockByName(name).orElseThrow(() -> BusinessException.conflict("Opération concurrente, réessayer"));
    }

    private List<RegistrationView> enrich(List<Registration> rows) {
        Map<Long, Object> slotCache = new HashMap<>();
        List<RegistrationView> out = new ArrayList<>();
        for (Registration r : rows) {
            Object slot = null;
            if (r.getSlotId() != null) {
                slot = slotCache.computeIfAbsent(r.getSlotId(), this::slotOrNull);
            }
            out.add(new RegistrationView(r, slot));
        }
        return out;
    }

    /**
     * Mode dégradé : si course-service est indisponible, la liste est tout de même renvoyée,
     * avec un résumé du créneau reconstitué depuis les horaires copiés localement.
     */
    private Object slotOrNull(Long slotId) {
        try {
            return courseGateway.getSlot(slotId);
        } catch (BusinessException e) {
            log.warn("Détail du créneau {} indisponible : {}", slotId, e.getMessage());
            return null;
        }
    }

    private RegistrationView view(Registration r, SlotView slot) {
        return new RegistrationView(r, slot);
    }

    private static LocalDateTime now() {
        return LocalDateTime.now(ZoneId.systemDefault());
    }

    private static boolean overlaps(LocalDateTime s1, LocalDateTime e1, LocalDateTime s2, LocalDateTime e2) {
        return s1.isBefore(e2) && s2.isBefore(e1);
    }

    private static int isoWeek(LocalDateTime t) {
        return t.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR);
    }

    private static boolean sameIsoWeek(LocalDateTime a, LocalDateTime b) {
        return a.get(IsoFields.WEEK_BASED_YEAR) == b.get(IsoFields.WEEK_BASED_YEAR) && isoWeek(a) == isoWeek(b);
    }
}

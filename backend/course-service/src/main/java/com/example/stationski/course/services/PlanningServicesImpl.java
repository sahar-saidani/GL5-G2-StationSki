package com.example.stationski.course.services;

import com.example.stationski.common.BusinessException;
import com.example.stationski.common.Checks;
import com.example.stationski.course.clients.RegistrationGateway;
import com.example.stationski.course.dto.Requests;
import com.example.stationski.course.entities.Course;
import com.example.stationski.course.entities.Instructor;
import com.example.stationski.course.entities.InstructorAvailability;
import com.example.stationski.course.entities.PlanningSlot;
import com.example.stationski.course.entities.SlotStatus;
import com.example.stationski.course.entities.TypeCourse;
import com.example.stationski.course.repositories.ICourseRepository;
import com.example.stationski.course.repositories.IInstructorRepository;
import com.example.stationski.course.repositories.InstructorAvailabilityRepository;
import com.example.stationski.course.repositories.PlanningSlotRepository;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(isolation = Isolation.READ_COMMITTED)
public class PlanningServicesImpl implements IPlanningServices {
    private static final String INSTRUCTOR = "Moniteur";
    private static final String SLOT = "Créneau";

    private final PlanningSlotRepository slots;
    private final InstructorAvailabilityRepository availabilities;
    private final IInstructorRepository instructors;
    private final ICourseRepository courses;
    private final RegistrationGateway registrationGateway;

    @Override
    public InstructorAvailability addAvailability(Long instructorId, Requests.Availability input) {
        Checks.id(instructorId);
        Instructor instructor = instructors.lockById(instructorId)
                .orElseThrow(() -> BusinessException.missing(INSTRUCTOR));
        Checks.require(input.getDayOfWeek() != null && input.getStartTime() != null && input.getEndTime() != null
                && input.getStartTime().isBefore(input.getEndTime()),
                "Jour et heures valides requis (sans passage à minuit)");
        Checks.require(input.getValidFrom() != null && input.getValidUntil() != null
                && !input.getValidFrom().isAfter(input.getValidUntil()), "Période de validité invalide");
        InstructorAvailability a = new InstructorAvailability();
        a.setInstructor(instructor);
        a.setDayOfWeek(input.getDayOfWeek());
        a.setStartTime(input.getStartTime());
        a.setEndTime(input.getEndTime());
        a.setValidFrom(input.getValidFrom());
        a.setValidUntil(input.getValidUntil());
        return availabilities.save(a);
    }

    @Override
    @Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
    public List<InstructorAvailability> availability(Long id) {
        return findAvailability(id);
    }

    private List<InstructorAvailability> findAvailability(Long id) {
        Checks.id(id);
        instructors.findById(id).orElseThrow(() -> BusinessException.missing(INSTRUCTOR));
        return availabilities.findByInstructor_NumInstructor(id);
    }

    @Override
    @Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
    public PlanningSlot get(Long id) {
        Checks.id(id);
        return slots.findById(id).orElseThrow(() -> BusinessException.missing(SLOT));
    }

    @Override
    public PlanningSlot create(Requests.Slot input) {
        return save(new PlanningSlot(), input);
    }

    @Override
    public PlanningSlot update(Long id, Requests.Slot input) {
        Checks.id(id);
        PlanningSlot current = slots.lockById(id).orElseThrow(() -> BusinessException.missing(SLOT));
        if (current.getStatus() == SlotStatus.CANCELLED) {
            throw BusinessException.conflict("Créneau annulé non modifiable");
        }
        if (!current.getStartTime().isAfter(LocalDateTime.now(ZoneId.systemDefault()))) {
            throw BusinessException.conflict("Créneau commencé non modifiable");
        }
        // Ne jamais déplacer silencieusement le rendez-vous confirmé d'un skieur (données du registration-service).
        if (registrationGateway.slotHasRegistrations(id)) {
            throw BusinessException.conflict("Créneau avec historique d'inscriptions non modifiable");
        }
        return save(current, input);
    }

    private PlanningSlot save(PlanningSlot slot, Requests.Slot input) {
        Checks.id(input.getCourseId());
        Checks.id(input.getInstructorId());
        Checks.require(input.getStartTime() != null && input.getEndTime() != null
                && input.getStartTime().isBefore(input.getEndTime())
                && input.getStartTime().isAfter(LocalDateTime.now(ZoneId.systemDefault()))
                && input.getStartTime().toLocalDate().equals(input.getEndTime().toLocalDate()),
                "Créneau futur, de durée positive et sur une même journée requis");
        Course course = courses.lockById(input.getCourseId()).orElseThrow(() -> BusinessException.missing("Cours"));
        Instructor instructor = instructors.lockById(input.getInstructorId())
                .orElseThrow(() -> BusinessException.missing(INSTRUCTOR));
        if (!instructor.getCourses().contains(course)) {
            throw BusinessException.conflict("Ce moniteur n'est pas associé au cours");
        }
        int ceiling = course.getTypeCourse() == TypeCourse.INDIVIDUAL ? 1 : 6;
        Checks.require(input.getMaxCapacity() != null && input.getMaxCapacity() > 0 && input.getMaxCapacity() <= ceiling,
                "Capacité requise : 1 en individuel, au plus 6 en collectif");
        boolean covered = findAvailability(instructor.getNumInstructor()).stream()
                .anyMatch(a -> input.getStartTime().getDayOfWeek().equals(a.getDayOfWeek())
                        && !input.getStartTime().toLocalDate().isBefore(a.getValidFrom())
                        && !input.getEndTime().toLocalDate().isAfter(a.getValidUntil())
                        && !input.getStartTime().toLocalTime().isBefore(a.getStartTime())
                        && !input.getEndTime().toLocalTime().isAfter(a.getEndTime()));
        if (!covered) {
            throw BusinessException.conflict("Créneau hors des disponibilités du moniteur");
        }
        boolean overlap = slots.findAll().stream()
                .anyMatch(s -> !s.getId().equals(slot.getId()) && s.getStatus() != SlotStatus.CANCELLED
                        && s.getInstructor().getNumInstructor().equals(input.getInstructorId())
                        && TimeRanges.overlaps(s.getStartTime(), s.getEndTime(), input.getStartTime(), input.getEndTime()));
        if (overlap) {
            throw BusinessException.conflict("Le moniteur a déjà un cours sur ce créneau");
        }
        slot.setCourse(course);
        slot.setInstructor(instructor);
        slot.setStartTime(input.getStartTime());
        slot.setEndTime(input.getEndTime());
        slot.setMaxCapacity(input.getMaxCapacity());
        slot.setStatus(SlotStatus.OPEN);
        return slots.save(slot);
    }

    /**
     * Annule le créneau puis demande à registration-service d'annuler les inscriptions liées.
     * Si cet appel échoue, l'exception annule aussi la transaction locale (créneau resté actif).
     */
    @Override
    public void cancel(Long id) {
        Checks.id(id);
        PlanningSlot slot = slots.lockById(id).orElseThrow(() -> BusinessException.missing(SLOT));
        if (!slot.getStartTime().isAfter(LocalDateTime.now(ZoneId.systemDefault()))) {
            throw BusinessException.conflict("Créneau commencé non annulable");
        }
        slot.setStatus(SlotStatus.CANCELLED);
        registrationGateway.cancelAllForSlot(id);
    }

    @Override
    @Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
    public List<PlanningSlot> search(LocalDateTime from, LocalDateTime to, Long courseId, Long instructorId,
                                     boolean available) {
        Checks.require(from != null && to != null && from.isBefore(to), "Période de recherche invalide");
        if (courseId != null) {
            Checks.id(courseId);
            courses.findById(courseId).orElseThrow(() -> BusinessException.missing("Cours"));
        }
        if (instructorId != null) {
            Checks.id(instructorId);
            instructors.findById(instructorId).orElseThrow(() -> BusinessException.missing(INSTRUCTOR));
        }
        return slots.findAll().stream()
                .filter(s -> TimeRanges.overlaps(s.getStartTime(), s.getEndTime(), from, to)
                        && (courseId == null || s.getCourse().getNumCourse().equals(courseId))
                        && (instructorId == null || s.getInstructor().getNumInstructor().equals(instructorId))
                        && (!available || (s.getStatus() == SlotStatus.OPEN
                        && s.getStartTime().isAfter(LocalDateTime.now(ZoneId.systemDefault())))))
                .sorted(Comparator.comparing(PlanningSlot::getStartTime))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
    public PlanningSlot nextAvailableSlot(Long courseId) {
        Checks.id(courseId);
        courses.findById(courseId).orElseThrow(() -> BusinessException.missing("Cours"));
        LocalDateTime now = LocalDateTime.now(ZoneId.systemDefault());
        return slots.findAll().stream()
                .filter(s -> s.getCourse().getNumCourse().equals(courseId)
                        && s.getStatus() == SlotStatus.OPEN && s.getStartTime().isAfter(now))
                .min(Comparator.comparing(PlanningSlot::getStartTime))
                .orElseThrow(() -> BusinessException.conflict("Aucun créneau disponible pour ce cours"));
    }

    @Override
    public PlanningSlot changeStatus(Long id, SlotStatus status) {
        Checks.id(id);
        Checks.require(status == SlotStatus.OPEN || status == SlotStatus.FULL,
                "Seuls OPEN et FULL peuvent être demandés (l'annulation passe par DELETE)");
        PlanningSlot slot = slots.lockById(id).orElseThrow(() -> BusinessException.missing(SLOT));
        if (slot.getStatus() == SlotStatus.CANCELLED) {
            throw BusinessException.conflict("Créneau annulé");
        }
        slot.setStatus(status);
        return slots.save(slot);
    }
}

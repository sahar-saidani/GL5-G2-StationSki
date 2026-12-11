package com.example.stationski.course.services;

import com.example.stationski.common.BusinessException;
import com.example.stationski.common.Checks;
import com.example.stationski.course.entities.Course;
import com.example.stationski.course.entities.Instructor;
import com.example.stationski.course.entities.SlotStatus;
import com.example.stationski.course.entities.Support;
import com.example.stationski.course.repositories.ICourseRepository;
import com.example.stationski.course.repositories.IInstructorRepository;
import com.example.stationski.course.repositories.InstructorAvailabilityRepository;
import com.example.stationski.course.repositories.PlanningSlotRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@RequiredArgsConstructor
@Service
@Transactional
public class InstructorServicesImpl implements IInstructorServices {

    private final IInstructorRepository instructorRepository;
    private final ICourseRepository courseRepository;
    private final PlanningSlotRepository slotRepository;
    private final InstructorAvailabilityRepository availabilityRepository;

    @Override
    public Instructor addInstructor(Instructor instructor) {
        Checks.require(instructor.getNumInstructor() == null, "Identifiant généré à la création");
        validate(instructor);
        Checks.require(instructor.getCourses() == null || instructor.getCourses().isEmpty(),
                "Utiliser la route d'affectation des cours");
        instructor.setCourses(new HashSet<>());
        Instructor saved = instructorRepository.save(instructor);
        log.info("Instructor created with id={}", saved.getNumInstructor());
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Instructor> retrieveAllInstructors() {
        return instructorRepository.findAll();
    }

    @Override
    public Instructor updateInstructor(Instructor instructor) {
        validate(instructor);
        Instructor current = findInstructor(instructor.getNumInstructor());
        current.setFirstName(instructor.getFirstName());
        current.setLastName(instructor.getLastName());
        current.setDateOfHire(instructor.getDateOfHire());
        return instructorRepository.save(current);
    }

    @Override
    @Transactional(readOnly = true)
    public Instructor retrieveInstructor(Long numInstructor) {
        return findInstructor(numInstructor);
    }

    private Instructor findInstructor(Long numInstructor) {
        Checks.id(numInstructor);
        return instructorRepository.findById(numInstructor).orElseThrow(() -> BusinessException.missing("Moniteur"));
    }

    @Override
    public Instructor addInstructorAndAssignToCourse(Instructor instructor, Long numCourse) {
        Instructor saved = addInstructor(instructor);
        return assignCourse(saved.getNumInstructor(), numCourse);
    }

    private void validate(Instructor instructor) {
        Checks.text(instructor.getFirstName(), "Prénom");
        Checks.text(instructor.getLastName(), "Nom");
        Checks.require(instructor.getDateOfHire() != null
                        && !instructor.getDateOfHire().isAfter(LocalDate.now(ZoneId.systemDefault())),
                "Date d'embauche présente ou passée requise");
    }

    @Override
    public Instructor assignCourse(Long id, Long courseId) {
        Checks.id(id);
        Checks.id(courseId);
        Course course = courseRepository.lockById(courseId).orElseThrow(() -> BusinessException.missing("Cours"));
        Instructor instructor = findInstructor(id);
        if (!instructorRepository.findByCourses_NumCourse(courseId).isEmpty()) {
            throw BusinessException.conflict("Cours déjà associé à un moniteur");
        }
        instructor.getCourses().add(course);
        return instructorRepository.save(instructor);
    }

    @Override
    public Instructor unassignCourse(Long id, Long courseId) {
        Checks.id(courseId);
        Course course = courseRepository.lockById(courseId).orElseThrow(() -> BusinessException.missing("Cours"));
        Instructor instructor = findInstructor(id);
        if (slotRepository.existsByCourse_NumCourseAndInstructor_NumInstructorAndStatusNotAndEndTimeAfter(
                courseId, id, SlotStatus.CANCELLED, LocalDateTime.now(ZoneId.systemDefault()))) {
            throw BusinessException.conflict("Annuler les créneaux futurs avant de retirer le cours");
        }
        if (!instructor.getCourses().remove(course)) {
            throw BusinessException.conflict("Association inexistante");
        }
        return instructorRepository.save(instructor);
    }

    @Override
    public void removeInstructor(Long id) {
        Instructor instructor = findInstructor(id);
        if (!instructor.getCourses().isEmpty()
                || slotRepository.existsByInstructor_NumInstructor(id)
                || availabilityRepository.existsByInstructor_NumInstructor(id)) {
            throw BusinessException.conflict(
                    "Moniteur associé à des cours, créneaux ou disponibilités : suppression refusée");
        }
        instructorRepository.delete(instructor);
    }

    @Override
    @Transactional(readOnly = true)
    public Set<Course> courses(Long id) {
        return findInstructor(id).getCourses();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Instructor> search(String name) {
        String query = name.toLowerCase(Locale.ROOT);
        return instructorRepository.findAll().stream()
                .filter(i -> (i.getFirstName() + " " + i.getLastName()).toLowerCase(Locale.ROOT).contains(query))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<Long> courseIdsOfInstructor(Long instructorId, Support support) {
        Checks.require(support != null, "Support requis");
        return findInstructor(instructorId).getCourses().stream()
                .filter(c -> c.getSupport() == support)
                .map(Course::getNumCourse)
                .collect(Collectors.toList());
    }
}

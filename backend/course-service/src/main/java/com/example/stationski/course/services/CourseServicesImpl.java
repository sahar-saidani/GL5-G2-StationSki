package com.example.stationski.course.services;

import com.example.stationski.common.BusinessException;
import com.example.stationski.common.Checks;
import com.example.stationski.course.clients.RegistrationGateway;
import com.example.stationski.course.entities.Course;
import com.example.stationski.course.entities.Instructor;
import com.example.stationski.course.entities.Support;
import com.example.stationski.course.entities.TypeCourse;
import com.example.stationski.course.repositories.ICourseRepository;
import com.example.stationski.course.repositories.IInstructorRepository;
import com.example.stationski.course.repositories.PlanningSlotRepository;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@RequiredArgsConstructor
@Service
@Transactional
public class CourseServicesImpl implements ICourseServices {

    private final ICourseRepository courseRepository;
    private final PlanningSlotRepository slotRepository;
    private final IInstructorRepository instructorRepository;
    private final RegistrationGateway registrationGateway;

    @Override
    @Transactional(readOnly = true)
    public List<Course> retrieveAllCourses() {
        return courseRepository.findAll();
    }

    @Override
    public Course addCourse(Course course) {
        Checks.require(course.getNumCourse() == null, "Identifiant généré à la création");
        validate(course);
        Course saved = courseRepository.save(course);
        log.info("Course created with id={}", saved.getNumCourse());
        return saved;
    }

    @Override
    public Course updateCourse(Course course) {
        validate(course);
        Checks.id(course.getNumCourse());
        Course current = courseRepository.lockById(course.getNumCourse())
                .orElseThrow(() -> BusinessException.missing("Cours"));
        boolean identityChanged = current.getTypeCourse() != course.getTypeCourse()
                || current.getSupport() != course.getSupport()
                || current.getLevel() != course.getLevel();
        if (identityChanged && (hasRegistrations(current.getNumCourse())
                || slotRepository.existsByCourse_NumCourse(current.getNumCourse()))) {
            throw BusinessException.conflict(
                    "Type, support et niveau immuables pour un cours planifié ou ayant des inscriptions");
        }
        current.setLevel(course.getLevel());
        current.setTypeCourse(course.getTypeCourse());
        current.setSupport(course.getSupport());
        current.setPrice(course.getPrice());
        current.setTimeSlot(course.getTimeSlot());
        return courseRepository.save(current);
    }

    @Override
    @Transactional(readOnly = true)
    public Course retrieveCourse(Long numCourse) {
        return findCourse(numCourse);
    }

    private Course findCourse(Long numCourse) {
        Checks.id(numCourse);
        return courseRepository.findById(numCourse).orElseThrow(() -> BusinessException.missing("Cours"));
    }

    private void validate(Course course) {
        Checks.require(course.getLevel() > 0 && course.getTypeCourse() != null && course.getSupport() != null,
                "Niveau positif, type et support requis");
        Checks.price(course.getPrice());
        Checks.require(course.getTimeSlot() >= 0, "Ancien timeSlot positif ou nul requis");
    }

    private boolean hasRegistrations(Long courseId) {
        return registrationGateway.courseHasRegistrations(courseId);
    }

    @Override
    public void removeCourse(Long id) {
        Course course = findCourse(id);
        if (slotRepository.existsByCourse_NumCourse(id)
                || !instructorRepository.findByCourses_NumCourse(id).isEmpty()
                || hasRegistrations(id)) {
            throw BusinessException.conflict(
                    "Cours associé à un moniteur, des inscriptions ou des créneaux : suppression refusée");
        }
        courseRepository.delete(course);
        log.info("Course id={} deleted", id);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Course> search(TypeCourse type, Support support, Integer level) {
        if (level != null) {
            Checks.require(level > 0, "Niveau positif requis");
        }
        return courseRepository.findAll().stream()
                .filter(c -> (type == null || c.getTypeCourse() == type)
                        && (support == null || c.getSupport() == support)
                        && (level == null || c.getLevel() == level))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<Map<String, Object>> registrations(Long id) {
        findCourse(id);
        return registrationGateway.registrationsOfCourse(id);
    }

    @Override
    @Transactional(readOnly = true)
    public long participants(Long id) {
        findCourse(id);
        return registrationGateway.participantsOfCourse(id);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Instructor> instructors(Long id) {
        findCourse(id);
        return instructorRepository.findByCourses_NumCourse(id);
    }
}

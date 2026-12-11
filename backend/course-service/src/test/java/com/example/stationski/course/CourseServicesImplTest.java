package com.example.stationski.course;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.stationski.common.BusinessException;
import com.example.stationski.course.clients.RegistrationGateway;
import com.example.stationski.course.entities.Course;
import com.example.stationski.course.entities.Support;
import com.example.stationski.course.entities.TypeCourse;
import com.example.stationski.course.repositories.ICourseRepository;
import com.example.stationski.course.repositories.IInstructorRepository;
import com.example.stationski.course.repositories.PlanningSlotRepository;
import com.example.stationski.course.services.CourseServicesImpl;
import java.util.Collections;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class CourseServicesImplTest {

    private ICourseRepository courseRepository;
    private PlanningSlotRepository slotRepository;
    private IInstructorRepository instructorRepository;
    private RegistrationGateway registrationGateway;
    private CourseServicesImpl service;

    @BeforeEach
    void setUp() {
        courseRepository = mock(ICourseRepository.class);
        slotRepository = mock(PlanningSlotRepository.class);
        instructorRepository = mock(IInstructorRepository.class);
        registrationGateway = mock(RegistrationGateway.class);
        service = new CourseServicesImpl(courseRepository, slotRepository, instructorRepository, registrationGateway);
    }

    private Course course() {
        Course c = new Course();
        c.setNumCourse(1L);
        c.setLevel(2);
        c.setTypeCourse(TypeCourse.INDIVIDUAL);
        c.setSupport(Support.SKI);
        c.setPrice(50f);
        return c;
    }

    @Test
    void removeIsRefusedWhenRegistrationsExistInRegistrationService() {
        when(courseRepository.findById(1L)).thenReturn(Optional.of(course()));
        when(slotRepository.existsByCourse_NumCourse(1L)).thenReturn(false);
        when(instructorRepository.findByCourses_NumCourse(1L)).thenReturn(Collections.emptyList());
        when(registrationGateway.courseHasRegistrations(1L)).thenReturn(true);

        BusinessException ex = assertThrows(BusinessException.class, () -> service.removeCourse(1L));
        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        verify(courseRepository, never()).delete(any());
    }

    @Test
    void removeSucceedsWhenCourseIsUnused() {
        Course c = course();
        when(courseRepository.findById(1L)).thenReturn(Optional.of(c));
        when(instructorRepository.findByCourses_NumCourse(1L)).thenReturn(Collections.emptyList());
        when(registrationGateway.courseHasRegistrations(1L)).thenReturn(false);

        service.removeCourse(1L);

        verify(courseRepository).delete(c);
    }

    @Test
    void addCourseRequiresPositiveLevel() {
        Course c = course();
        c.setNumCourse(null);
        c.setLevel(0);
        assertThrows(BusinessException.class, () -> service.addCourse(c));
    }

    @Test
    void typeCannotChangeOnceRegistrationsExist() {
        Course current = course();
        when(courseRepository.lockById(1L)).thenReturn(Optional.of(current));
        when(registrationGateway.courseHasRegistrations(1L)).thenReturn(true);
        Course update = course();
        update.setTypeCourse(TypeCourse.COLLECTIVE_ADULT);

        assertThrows(BusinessException.class, () -> service.updateCourse(update));
    }
}

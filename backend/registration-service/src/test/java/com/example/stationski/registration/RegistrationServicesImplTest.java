package com.example.stationski.registration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.stationski.common.BusinessException;
import com.example.stationski.registration.clients.CourseGateway;
import com.example.stationski.registration.clients.SkierGateway;
import com.example.stationski.registration.dto.RegistrationView;
import com.example.stationski.registration.dto.SkierView;
import com.example.stationski.registration.dto.SlotView;
import com.example.stationski.registration.entities.Registration;
import com.example.stationski.registration.entities.ResourceLock;
import com.example.stationski.registration.repositories.IRegistrationRepository;
import com.example.stationski.registration.repositories.ResourceLockRepository;
import com.example.stationski.registration.services.RegistrationServicesImpl;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class RegistrationServicesImplTest {

    private IRegistrationRepository registrations;
    private ResourceLockRepository locks;
    private SkierGateway skierGateway;
    private CourseGateway courseGateway;
    private RegistrationServicesImpl service;

    @BeforeEach
    void setUp() {
        registrations = mock(IRegistrationRepository.class);
        locks = mock(ResourceLockRepository.class);
        skierGateway = mock(SkierGateway.class);
        courseGateway = mock(CourseGateway.class);
        service = new RegistrationServicesImpl(registrations, locks, skierGateway, courseGateway);
        when(locks.lockByName(anyString())).thenAnswer(i -> Optional.of(new ResourceLock(i.getArgument(0))));
        when(registrations.findBySkierId(any())).thenReturn(Collections.emptyList());
        when(registrations.save(any(Registration.class))).thenAnswer(i -> {
            Registration r = i.getArgument(0);
            r.setNumRegistration(99L);
            return r;
        });
    }

    private SkierView skier(LocalDate birth) {
        SkierView s = new SkierView();
        s.setNumSkier(1L);
        s.setDateOfBirth(birth);
        return s;
    }

    private SlotView slot(String type, int capacity, String status) {
        SlotView slot = new SlotView();
        slot.setId(7L);
        SlotView.CourseView course = new SlotView.CourseView();
        course.setNumCourse(3L);
        course.setTypeCourse(type);
        slot.setCourse(course);
        slot.setStartTime(LocalDateTime.now().plusDays(3));
        slot.setEndTime(LocalDateTime.now().plusDays(3).plusHours(1));
        slot.setMaxCapacity(capacity);
        slot.setStatus(status);
        return slot;
    }

    @Test
    void registersAnAdultOnAnAdultCourse() {
        when(skierGateway.getSkier(1L)).thenReturn(skier(LocalDate.now().minusYears(30)));
        when(courseGateway.getSlot(7L)).thenReturn(slot("COLLECTIVE_ADULT", 5, "OPEN"));
        when(registrations.countBySlotIdAndCancelledFalse(7L)).thenReturn(0L);

        RegistrationView view = service.registerSlot(1L, 7L);

        assertEquals(99L, view.getNumRegistration());
        assertEquals(3L, view.getCourseId());
        verify(courseGateway, never()).changeSlotStatus(anyLong(), anyString());
    }

    @Test
    void lastPlaceMarksTheSlotFullInCourseService() {
        when(skierGateway.getSkier(1L)).thenReturn(skier(LocalDate.now().minusYears(30)));
        when(courseGateway.getSlot(7L)).thenReturn(slot("INDIVIDUAL", 1, "OPEN"));
        when(registrations.countBySlotIdAndCancelledFalse(7L)).thenReturn(0L);

        service.registerSlot(1L, 7L);

        verify(courseGateway).changeSlotStatus(7L, "FULL");
    }

    @Test
    void childCannotJoinAnAdultCourse() {
        when(skierGateway.getSkier(1L)).thenReturn(skier(LocalDate.now().minusYears(10)));
        when(courseGateway.getSlot(7L)).thenReturn(slot("COLLECTIVE_ADULT", 5, "OPEN"));

        BusinessException ex = assertThrows(BusinessException.class, () -> service.registerSlot(1L, 7L));
        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        verify(registrations, never()).save(any());
    }

    @Test
    void fullSlotIsRefused() {
        when(skierGateway.getSkier(1L)).thenReturn(skier(LocalDate.now().minusYears(30)));
        when(courseGateway.getSlot(7L)).thenReturn(slot("COLLECTIVE_ADULT", 2, "OPEN"));
        when(registrations.countBySlotIdAndCancelledFalse(7L)).thenReturn(2L);

        BusinessException ex = assertThrows(BusinessException.class, () -> service.registerSlot(1L, 7L));
        assertEquals("Capacité du créneau atteinte", ex.getMessage());
    }

    @Test
    void overlappingRegistrationIsRefused() {
        SlotView slot = slot("COLLECTIVE_ADULT", 5, "OPEN");
        when(skierGateway.getSkier(1L)).thenReturn(skier(LocalDate.now().minusYears(30)));
        when(courseGateway.getSlot(7L)).thenReturn(slot);
        Registration existing = new Registration();
        existing.setSkierId(1L);
        existing.setCourseId(99L);
        existing.setSlotStart(slot.getStartTime().minusMinutes(30));
        existing.setSlotEnd(slot.getEndTime().minusMinutes(30));
        when(registrations.findBySkierId(1L)).thenReturn(Collections.singletonList(existing));

        assertThrows(BusinessException.class, () -> service.registerSlot(1L, 7L));
    }

    @Test
    void cancelledSlotIsRefused() {
        when(skierGateway.getSkier(1L)).thenReturn(skier(LocalDate.now().minusYears(30)));
        when(courseGateway.getSlot(7L)).thenReturn(slot("COLLECTIVE_ADULT", 5, "CANCELLED"));

        assertThrows(BusinessException.class, () -> service.registerSlot(1L, 7L));
    }

    @Test
    void cancelReopensAFullSlot() {
        Registration r = new Registration();
        r.setNumRegistration(5L);
        r.setSkierId(1L);
        r.setSlotId(7L);
        r.setSlotStart(LocalDateTime.now().plusDays(2));
        when(registrations.findById(5L)).thenReturn(Optional.of(r));
        when(courseGateway.getSlot(7L)).thenReturn(slot("INDIVIDUAL", 1, "FULL"));

        service.cancel(5L);

        verify(courseGateway).changeSlotStatus(eq(7L), eq("OPEN"));
    }

    private static long anyLong() {
        return org.mockito.ArgumentMatchers.anyLong();
    }
}

package com.example.stationski.course.services;

import com.example.stationski.course.dto.Requests;
import com.example.stationski.course.entities.InstructorAvailability;
import com.example.stationski.course.entities.PlanningSlot;
import com.example.stationski.course.entities.SlotStatus;
import java.time.LocalDateTime;
import java.util.List;

public interface IPlanningServices {
    InstructorAvailability addAvailability(Long instructorId, Requests.Availability input);

    List<InstructorAvailability> availability(Long instructorId);

    PlanningSlot get(Long id);

    PlanningSlot create(Requests.Slot input);

    PlanningSlot update(Long id, Requests.Slot input);

    void cancel(Long id);

    List<PlanningSlot> search(LocalDateTime from, LocalDateTime to, Long courseId, Long instructorId, boolean available);

    /** Prochain créneau ouvert d'un cours (utilisé par registration-service). */
    PlanningSlot nextAvailableSlot(Long courseId);

    /** OPEN <-> FULL, piloté par registration-service selon la capacité. */
    PlanningSlot changeStatus(Long id, SlotStatus status);
}

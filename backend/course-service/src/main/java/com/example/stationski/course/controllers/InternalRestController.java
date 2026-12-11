package com.example.stationski.course.controllers;

import com.example.stationski.course.entities.PlanningSlot;
import com.example.stationski.course.entities.SlotStatus;
import com.example.stationski.course.entities.Support;
import com.example.stationski.course.services.IInstructorServices;
import com.example.stationski.course.services.IPlanningServices;
import io.swagger.v3.oas.annotations.Hidden;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Endpoints réservés aux autres microservices ; la gateway bloque /**\/internal/**. */
@Hidden
@RestController
@RequestMapping
@RequiredArgsConstructor
public class InternalRestController {

    private final IPlanningServices planningServices;
    private final IInstructorServices instructorServices;

    @GetMapping("/planning/internal/courses/{courseId}/next-slot")
    public PlanningSlot nextSlot(@PathVariable Long courseId) {
        return planningServices.nextAvailableSlot(courseId);
    }

    @PutMapping("/planning/internal/slots/{id}/status")
    public PlanningSlot changeStatus(@PathVariable Long id, @RequestParam("value") SlotStatus value) {
        return planningServices.changeStatus(id, value);
    }

    @GetMapping("/instructor/internal/{id}/course-ids")
    public List<Long> courseIds(@PathVariable Long id, @RequestParam("support") Support support) {
        return instructorServices.courseIdsOfInstructor(id, support);
    }
}

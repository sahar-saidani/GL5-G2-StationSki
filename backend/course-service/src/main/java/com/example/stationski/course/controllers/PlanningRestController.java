package com.example.stationski.course.controllers;

import com.example.stationski.course.dto.Requests;
import com.example.stationski.course.entities.InstructorAvailability;
import com.example.stationski.course.entities.PlanningSlot;
import com.example.stationski.course.services.IPlanningServices;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Planning")
@RestController
@RequestMapping("/planning")
@RequiredArgsConstructor
public class PlanningRestController {

    private final IPlanningServices service;

    @PostMapping("/availability/{instructorId}")
    public InstructorAvailability add(@PathVariable Long instructorId, @RequestBody Requests.Availability input) {
        return service.addAvailability(instructorId, input);
    }

    @GetMapping("/instructors/{id}/availability")
    public List<InstructorAvailability> availability(@PathVariable Long id) {
        return service.availability(id);
    }

    @PostMapping("/slots")
    public PlanningSlot create(@RequestBody Requests.Slot input) {
        return service.create(input);
    }

    @GetMapping("/slots/{id}")
    public PlanningSlot get(@PathVariable Long id) {
        return service.get(id);
    }

    @PutMapping("/slots/{id}")
    public PlanningSlot update(@PathVariable Long id, @RequestBody Requests.Slot input) {
        return service.update(id, input);
    }

    @DeleteMapping("/slots/{id}")
    public void cancel(@PathVariable Long id) {
        service.cancel(id);
    }

    @GetMapping("/slots")
    public List<PlanningSlot> search(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @RequestParam(required = false) Long courseId, @RequestParam(required = false) Long instructorId) {
        return service.search(from, to, courseId, instructorId, false);
    }

    @GetMapping("/slots/available")
    public List<PlanningSlot> available(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @RequestParam(required = false) Long courseId) {
        return service.search(from, to, courseId, null, true);
    }
}

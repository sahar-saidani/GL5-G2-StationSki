package com.example.stationski.registration.controllers;

import com.example.stationski.registration.dto.RegistrationView;
import com.example.stationski.registration.services.IRegistrationServices;
import io.swagger.v3.oas.annotations.Hidden;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Endpoints réservés aux autres microservices (bloqués par la gateway). */
@Hidden
@RestController
@RequestMapping("/registration/internal")
@RequiredArgsConstructor
public class InternalRegistrationController {

    private final IRegistrationServices service;

    @GetMapping("/skier/{id}/exists")
    public boolean skierHasRegistrations(@PathVariable Long id) {
        return service.skierHasRegistrations(id);
    }

    @GetMapping("/course/{id}/exists")
    public boolean courseHasRegistrations(@PathVariable Long id) {
        return service.courseHasRegistrations(id);
    }

    @GetMapping("/slot/{id}/exists")
    public boolean slotHasRegistrations(@PathVariable Long id) {
        return service.slotHasRegistrations(id);
    }

    @GetMapping("/course/{id}")
    public List<RegistrationView> ofCourse(@PathVariable Long id) {
        return service.byCourse(id);
    }

    @GetMapping("/course/{id}/participants/count")
    public long participants(@PathVariable Long id) {
        return service.participants(id);
    }

    @PutMapping("/slot/{id}/cancel-all")
    public void cancelAllForSlot(@PathVariable Long id) {
        service.cancelAllForSlot(id);
    }

    @PostMapping("/skier/{skierId}/course/{courseId}/auto")
    public RegistrationView registerOnNextSlot(@PathVariable Long skierId, @PathVariable Long courseId) {
        return service.registerOnNextSlot(skierId, courseId);
    }
}

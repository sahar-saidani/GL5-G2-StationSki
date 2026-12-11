package com.example.stationski.registration.controllers;

import com.example.stationski.registration.dto.RegistrationView;
import com.example.stationski.registration.dto.Requests;
import com.example.stationski.registration.services.IRegistrationServices;
import io.swagger.v3.oas.annotations.Operation;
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

@Tag(name = "Inscriptions")
@RestController
@RequestMapping("/registration")
@RequiredArgsConstructor
public class RegistrationRestController {

    private final IRegistrationServices registrationServices;

    @PostMapping("/skier/{skierId}/slot/{slotId}")
    public RegistrationView register(@PathVariable Long skierId, @PathVariable Long slotId) {
        return registrationServices.registerSlot(skierId, slotId);
    }

    @GetMapping("/skier/{skierId}")
    public List<RegistrationView> bySkier(@PathVariable Long skierId) {
        return registrationServices.bySkier(skierId);
    }

    @DeleteMapping("/{id}")
    public void cancel(@PathVariable Long id) {
        registrationServices.cancel(id);
    }

    @GetMapping
    public List<RegistrationView> search(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @RequestParam(required = false) Long courseId) {
        return registrationServices.search(from, to, courseId);
    }

    @Operation(description = "Add Registration and Assign to Skier")
    @PutMapping("/addAndAssignToSkier/{numSkieur}")
    public RegistrationView addAndAssignToSkier(@RequestBody Requests.RegistrationInput registration,
                                                @PathVariable("numSkieur") Long numSkieur) {
        return registrationServices.addRegistrationAndAssignToSkier(registration, numSkieur);
    }

    @Operation(description = "Assign Registration to Course")
    @PutMapping("/assignToCourse/{numRegis}/{numSkieur}")
    public RegistrationView assignToCourse(@PathVariable("numRegis") Long numRegistration,
                                           @PathVariable("numSkieur") Long numCourse) {
        return registrationServices.assignRegistrationToCourse(numRegistration, numCourse);
    }

    @Operation(description = "Add Registration and Assign to Skier and Course")
    @PutMapping("/addAndAssignToSkierAndCourse/{numSkieur}/{numCourse}")
    public RegistrationView addAndAssignToSkierAndCourse(@RequestBody Requests.RegistrationInput registration,
                                                         @PathVariable("numSkieur") Long numSkieur,
                                                         @PathVariable("numCourse") Long numCourse) {
        return registrationServices.addRegistrationAndAssignToSkierAndCourse(registration, numSkieur, numCourse);
    }

    @Operation(description = "Identifiant du skieur le plus actif (le plus d'inscriptions non annulées)")
    @GetMapping("/mostActiveSkier")
    public Long mostActiveSkier() {
        return registrationServices.mostActiveSkier();
    }

    @Operation(description = "Numbers of the weeks when an instructor has given lessons in a given support")
    @GetMapping("/numWeeks/{numInstructor}/{support}")
    public List<Integer> numWeeksCourseOfInstructorBySupport(@PathVariable("numInstructor") Long numInstructor,
                                                             @PathVariable("support") String support) {
        return registrationServices.numWeeksCourseOfInstructorBySupport(numInstructor, support);
    }
}

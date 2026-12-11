package com.example.stationski.registration.services;

import com.example.stationski.registration.dto.RegistrationView;
import com.example.stationski.registration.dto.Requests;
import java.time.LocalDateTime;
import java.util.List;

public interface IRegistrationServices {
    RegistrationView registerSlot(Long skierId, Long slotId);

    RegistrationView registerOnNextSlot(Long skierId, Long courseId);

    void cancel(Long id);

    void cancelAllForSlot(Long slotId);

    List<RegistrationView> bySkier(Long id);

    List<RegistrationView> byCourse(Long courseId);

    long participants(Long courseId);

    List<RegistrationView> search(LocalDateTime from, LocalDateTime to, Long courseId);

    RegistrationView addRegistrationAndAssignToSkier(Requests.RegistrationInput input, Long numSkier);

    RegistrationView assignRegistrationToCourse(Long numRegistration, Long numCourse);

    RegistrationView addRegistrationAndAssignToSkierAndCourse(Requests.RegistrationInput input, Long numSkier,
                                                              Long numCourse);

    List<Integer> numWeeksCourseOfInstructorBySupport(Long numInstructor, String support);

    /** Identifiant du skieur ayant le plus d'inscriptions actives (null s'il n'y en a aucune). */
    Long mostActiveSkier();

    boolean skierHasRegistrations(Long skierId);

    boolean courseHasRegistrations(Long courseId);

    boolean slotHasRegistrations(Long slotId);
}

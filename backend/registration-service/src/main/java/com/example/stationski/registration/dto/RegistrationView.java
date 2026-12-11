package com.example.stationski.registration.dto;

import com.example.stationski.registration.entities.Registration;
import lombok.Getter;

/** Forme JSON identique au monolithe : numRegistration, numWeek, cancelled, skierId, courseId, planningSlot. */
@Getter
public class RegistrationView {
    private final Long numRegistration;
    private final int numWeek;
    private final boolean cancelled;
    private final Long skierId;
    private final Long courseId;
    private final Object planningSlot;

    public RegistrationView(Registration r, Object planningSlot) {
        this.numRegistration = r.getNumRegistration();
        this.numWeek = r.getNumWeek();
        this.cancelled = r.isCancelled();
        this.skierId = r.getSkierId();
        this.courseId = r.getCourseId();
        this.planningSlot = planningSlot;
    }
}

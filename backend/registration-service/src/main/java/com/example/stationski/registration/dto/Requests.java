package com.example.stationski.registration.dto;

import lombok.Getter;
import lombok.Setter;

public final class Requests {
    private Requests() { }

    @Getter @Setter
    public static class SlotRef {
        private Long id;
    }

    @Getter @Setter
    public static class RegistrationInput {
        private Long numRegistration;
        private int numWeek;
        private SlotRef planningSlot;
    }
}

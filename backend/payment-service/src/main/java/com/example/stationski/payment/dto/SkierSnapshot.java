package com.example.stationski.payment.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

/** Vue minimale d'un skieur telle que renvoyée par skier-service. */
@Getter
@Setter
@JsonIgnoreProperties(ignoreUnknown = true)
public class SkierSnapshot {
    private Long numSkier;
    private String firstName;
    private String lastName;
    private SubscriptionSnapshot subscription;

    @Getter
    @Setter
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class SubscriptionSnapshot {
        private Long numSub;
        private String typeSub;
        private Float price;
        private LocalDate startDate;
        private LocalDate endDate;
    }
}

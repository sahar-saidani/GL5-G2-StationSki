package com.example.stationski.skier.dto;

import com.example.stationski.skier.entities.Color;
import com.example.stationski.skier.entities.Piste;
import com.example.stationski.skier.entities.Skier;
import com.example.stationski.skier.entities.Subscription;
import com.example.stationski.skier.entities.TypeSubscription;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

/** Charges utiles de l'API : jamais d'entité JPA liée directement au corps des requêtes. */
public final class Requests {
    private Requests() { }

    @Getter @Setter
    public static class PisteInput {
        private Long numPiste;
        private String namePiste;
        private Color color;
        private int length;
        private int slope;

        public Piste toEntity() {
            Piste piste = new Piste();
            piste.setNumPiste(numPiste);
            piste.setNamePiste(namePiste);
            piste.setColor(color);
            piste.setLength(length);
            piste.setSlope(slope);
            return piste;
        }
    }

    @Getter @Setter
    public static class SubscriptionInput {
        private Long numSub;
        private LocalDate startDate;
        private LocalDate endDate;
        private Float price;
        private TypeSubscription typeSub;

        public Subscription toEntity() {
            Subscription subscription = new Subscription();
            subscription.setNumSub(numSub);
            subscription.setStartDate(startDate);
            subscription.setEndDate(endDate);
            subscription.setPrice(price);
            subscription.setTypeSub(typeSub);
            return subscription;
        }
    }

    @Getter @Setter
    public static class SkierInput {
        private Long numSkier;
        private String firstName;
        private String lastName;
        private LocalDate dateOfBirth;
        private String city;
        private SubscriptionInput subscription;

        public Skier toEntity() {
            Skier skier = new Skier();
            skier.setNumSkier(numSkier);
            skier.setFirstName(firstName);
            skier.setLastName(lastName);
            skier.setDateOfBirth(dateOfBirth);
            skier.setCity(city);
            if (subscription != null) {
                skier.setSubscription(subscription.toEntity());
            }
            return skier;
        }
    }
}

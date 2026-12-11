package com.example.stationski.registration.entities;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Verrou applicatif. Le monolithe verrouillait les lignes Skier et PlanningSlot (PESSIMISTIC_WRITE) ;
 * ces lignes appartiennent désormais à d'autres bases : on verrouille ici une ligne "jeton" par
 * ressource ("skier:12", "slot:7") pour sérialiser les inscriptions concurrentes.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
public class ResourceLock {
    @Id
    private String name;

    public ResourceLock(String name) {
        this.name = name;
    }
}

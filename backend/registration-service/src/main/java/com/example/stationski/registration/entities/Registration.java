package com.example.stationski.registration.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Une inscription référence le skieur (skier-service), le cours et le créneau (course-service)
 * par IDENTIFIANT. Les horaires du créneau sont copiés au moment de l'inscription : ils servent
 * aux contrôles de conflit et aux recherches sans appel réseau.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(indexes = {
        @Index(name = "idx_reg_skier", columnList = "skierId"),
        @Index(name = "idx_reg_course", columnList = "courseId"),
        @Index(name = "idx_reg_slot", columnList = "slotId")})
public class Registration implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long numRegistration;
    private int numWeek;
    @Column(nullable = false, columnDefinition = "boolean default false")
    private boolean cancelled;
    private Long skierId;
    private Long courseId;
    private Long slotId;
    private LocalDateTime slotStart;
    private LocalDateTime slotEnd;
}

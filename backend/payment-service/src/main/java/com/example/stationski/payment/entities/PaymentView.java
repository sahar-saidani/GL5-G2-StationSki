package com.example.stationski.payment.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Modèle de lecture (côté "Query" de CQRS) alimenté par les événements. Table MySQL "payment". */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "payment", indexes = {
        @Index(name = "idx_payment_skier", columnList = "skierId"),
        @Index(name = "idx_payment_subscription", columnList = "subscriptionId")})
public class PaymentView {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true)
    private String aggregateId;
    private Long skierId;
    private String skierFirstName;
    private String skierLastName;
    private Long subscriptionId;
    private String subscriptionType;
    private Float subscriptionPrice;
    private LocalDate subscriptionStart;
    private LocalDate subscriptionEnd;
    @Column(precision = 12, scale = 2, nullable = false)
    private BigDecimal amount;
    private LocalDateTime paymentDate;
    private LocalDateTime paidAt;
    @Enumerated(EnumType.STRING)
    private PaymentMethod method;
    @Enumerated(EnumType.STRING)
    private PaymentStatus status;
    @Column(unique = true)
    private String transactionReference;
    @Column(nullable = false, unique = true)
    private String receiptNumber;
    @Column(precision = 12, scale = 2, nullable = false)
    private BigDecimal refundedAmount = BigDecimal.ZERO;
}

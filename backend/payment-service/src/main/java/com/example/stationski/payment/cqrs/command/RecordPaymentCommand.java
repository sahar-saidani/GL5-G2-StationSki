package com.example.stationski.payment.cqrs.command;

import com.example.stationski.payment.entities.PaymentMethod;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.axonframework.modelling.command.TargetAggregateIdentifier;

/** Commande : enregistrer un paiement (statut initial PENDING). */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RecordPaymentCommand {
    @TargetAggregateIdentifier
    private String paymentId;
    private Long skierId;
    private String skierFirstName;
    private String skierLastName;
    private Long subscriptionId;
    private String subscriptionType;
    private Float subscriptionPrice;
    private LocalDate subscriptionStart;
    private LocalDate subscriptionEnd;
    private BigDecimal amount;
    private PaymentMethod method;
    private String transactionReference;
    private String receiptNumber;
    private LocalDateTime paymentDate;
}

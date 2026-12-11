package com.example.stationski.payment.cqrs.event;

import com.example.stationski.payment.entities.PaymentMethod;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PaymentRecordedEvent {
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

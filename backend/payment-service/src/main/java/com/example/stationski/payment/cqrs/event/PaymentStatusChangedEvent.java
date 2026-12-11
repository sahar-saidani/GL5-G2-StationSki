package com.example.stationski.payment.cqrs.event;

import com.example.stationski.payment.entities.PaymentStatus;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PaymentStatusChangedEvent {
    private String paymentId;
    private PaymentStatus status;
    private LocalDateTime paidAt;
}

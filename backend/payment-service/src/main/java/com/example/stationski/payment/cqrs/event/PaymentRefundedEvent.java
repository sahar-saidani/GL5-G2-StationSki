package com.example.stationski.payment.cqrs.event;

import com.example.stationski.payment.entities.PaymentStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PaymentRefundedEvent {
    private String paymentId;
    private BigDecimal amount;
    private String reason;
    private LocalDateTime refundDate;
    private BigDecimal refundedTotal;
    private PaymentStatus status;
}

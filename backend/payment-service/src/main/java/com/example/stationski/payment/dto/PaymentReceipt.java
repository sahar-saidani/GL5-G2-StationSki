package com.example.stationski.payment.dto;

import com.example.stationski.payment.entities.PaymentMethod;
import com.example.stationski.payment.entities.PaymentStatus;
import com.example.stationski.payment.entities.RefundView;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class PaymentReceipt {
    private final String receiptNumber;
    private final Long paymentId;
    private final Long skierId;
    private final String skierName;
    private final Long subscriptionId;
    private final LocalDateTime createdAt;
    private final LocalDateTime paidAt;
    private final PaymentMethod method;
    private final PaymentStatus status;
    private final BigDecimal amount;
    private final BigDecimal refundedAmount;
    private final BigDecimal netAmount;
    private final List<RefundView> refunds;
}

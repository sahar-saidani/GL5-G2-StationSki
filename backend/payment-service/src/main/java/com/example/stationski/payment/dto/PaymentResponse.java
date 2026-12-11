package com.example.stationski.payment.dto;

import com.example.stationski.payment.entities.PaymentMethod;
import com.example.stationski.payment.entities.PaymentStatus;
import com.example.stationski.payment.entities.PaymentView;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Getter;

/** Forme JSON identique à celle du monolithe : skier et subscription imbriqués. */
@Getter
public class PaymentResponse {
    private final Long id;
    private final SkierRef skier;
    private final SubscriptionRef subscription;
    private final BigDecimal amount;
    private final LocalDateTime paymentDate;
    private final LocalDateTime paidAt;
    private final PaymentMethod method;
    private final PaymentStatus status;
    private final String transactionReference;
    private final String receiptNumber;
    private final BigDecimal refundedAmount;

    public PaymentResponse(PaymentView v) {
        this.id = v.getId();
        this.skier = new SkierRef(v.getSkierId(), v.getSkierFirstName(), v.getSkierLastName());
        this.subscription = new SubscriptionRef(v.getSubscriptionId(), v.getSubscriptionType(),
                v.getSubscriptionPrice(), v.getSubscriptionStart(), v.getSubscriptionEnd());
        this.amount = v.getAmount();
        this.paymentDate = v.getPaymentDate();
        this.paidAt = v.getPaidAt();
        this.method = v.getMethod();
        this.status = v.getStatus();
        this.transactionReference = v.getTransactionReference();
        this.receiptNumber = v.getReceiptNumber();
        this.refundedAmount = v.getRefundedAmount();
    }

    @Getter
    public static class SkierRef {
        private final Long numSkier;
        private final String firstName;
        private final String lastName;

        SkierRef(Long numSkier, String firstName, String lastName) {
            this.numSkier = numSkier;
            this.firstName = firstName;
            this.lastName = lastName;
        }
    }

    @Getter
    public static class SubscriptionRef {
        private final Long numSub;
        private final String typeSub;
        private final Float price;
        private final LocalDate startDate;
        private final LocalDate endDate;

        SubscriptionRef(Long numSub, String typeSub, Float price, LocalDate startDate, LocalDate endDate) {
            this.numSub = numSub;
            this.typeSub = typeSub;
            this.price = price;
            this.startDate = startDate;
            this.endDate = endDate;
        }
    }
}

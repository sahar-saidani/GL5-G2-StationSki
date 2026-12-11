package com.example.stationski.payment.dto;

import com.example.stationski.payment.entities.PaymentMethod;
import com.example.stationski.payment.entities.PaymentStatus;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

public final class Requests {
    private Requests() { }

    @Getter @Setter
    public static class PaymentInput {
        private Long skierId;
        private Long subscriptionId;
        private BigDecimal amount;
        private PaymentMethod method;
        private String transactionReference;
    }

    @Getter @Setter
    public static class PaymentState {
        private PaymentStatus status;
    }

    @Getter @Setter
    public static class RefundInput {
        private BigDecimal amount;
        private String reason;
    }
}

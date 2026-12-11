package com.example.stationski.payment.cqrs.query;

import com.example.stationski.payment.entities.PaymentMethod;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Requêtes (côté lecture de CQRS), traitées par {@link PaymentProjection}. */
public final class Queries {
    private Queries() { }

    @Data @NoArgsConstructor @AllArgsConstructor
    public static class GetPaymentByIdQuery {
        private Long id;
    }

    @Data @NoArgsConstructor @AllArgsConstructor
    public static class GetPaymentsBySkierQuery {
        private Long skierId;
    }

    @Data @NoArgsConstructor @AllArgsConstructor
    public static class GetPaymentsBySubscriptionQuery {
        private Long subscriptionId;
    }

    @Data @NoArgsConstructor @AllArgsConstructor
    public static class GetRefundsQuery {
        private Long paymentId;
    }

    /** method == null : tous moyens de paiement. */
    @Data @NoArgsConstructor @AllArgsConstructor
    public static class GetCollectedAmountQuery {
        private PaymentMethod method;
    }
}

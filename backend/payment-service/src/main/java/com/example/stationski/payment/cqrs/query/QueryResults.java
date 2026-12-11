package com.example.stationski.payment.cqrs.query;

import com.example.stationski.payment.entities.PaymentView;
import com.example.stationski.payment.entities.RefundView;
import java.util.ArrayList;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Enveloppes des réponses de type liste. Avec la sérialisation Jackson d'Axon, une List&lt;X&gt; perd son type
 * générique : les éléments reviennent en Map et Axon refuse la conversion ("not convertible to a List of the
 * expected response type"). Une classe concrète portant la liste conserve le type des éléments.
 */
public final class QueryResults {
    private QueryResults() { }

    @Data @NoArgsConstructor @AllArgsConstructor
    public static class PaymentList {
        private List<PaymentView> payments = new ArrayList<>();
    }

    @Data @NoArgsConstructor @AllArgsConstructor
    public static class RefundList {
        private List<RefundView> refunds = new ArrayList<>();
    }
}

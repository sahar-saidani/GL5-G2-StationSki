package com.example.stationski.payment.cqrs.query;

import com.example.stationski.payment.cqrs.event.PaymentRecordedEvent;
import com.example.stationski.payment.cqrs.event.PaymentRefundedEvent;
import com.example.stationski.payment.cqrs.event.PaymentStatusChangedEvent;
import com.example.stationski.payment.entities.PaymentView;
import com.example.stationski.payment.entities.RefundView;
import com.example.stationski.payment.repositories.PaymentViewRepository;
import com.example.stationski.payment.repositories.RefundViewRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.queryhandling.QueryHandler;
import org.springframework.stereotype.Component;

/**
 * Projecteur : transforme les événements en modèle de lecture MySQL et répond aux requêtes (@QueryHandler).
 * Le groupe de traitement "payment-projection" est un "tracking processor" (cf. application.yml).
 */
@Slf4j
@Component
@ProcessingGroup("payment-projection")
@RequiredArgsConstructor
public class PaymentProjection {

    private final PaymentViewRepository payments;
    private final RefundViewRepository refunds;

    // ------------------------------------------------------------------ événements -> modèle de lecture

    @EventHandler
    public void on(PaymentRecordedEvent event) {
        if (payments.findByAggregateId(event.getPaymentId()).isPresent()) {
            return;   // rejeu d'événement : idempotent
        }
        PaymentView view = new PaymentView();
        view.setAggregateId(event.getPaymentId());
        view.setSkierId(event.getSkierId());
        view.setSkierFirstName(event.getSkierFirstName());
        view.setSkierLastName(event.getSkierLastName());
        view.setSubscriptionId(event.getSubscriptionId());
        view.setSubscriptionType(event.getSubscriptionType());
        view.setSubscriptionPrice(event.getSubscriptionPrice());
        view.setSubscriptionStart(event.getSubscriptionStart());
        view.setSubscriptionEnd(event.getSubscriptionEnd());
        view.setAmount(event.getAmount());
        view.setMethod(event.getMethod());
        view.setTransactionReference(event.getTransactionReference());
        view.setReceiptNumber(event.getReceiptNumber());
        view.setPaymentDate(event.getPaymentDate());
        view.setStatus(com.example.stationski.payment.entities.PaymentStatus.PENDING);
        view.setRefundedAmount(BigDecimal.ZERO);
        payments.save(view);
        log.info("Projection : paiement {} créé", event.getPaymentId());
    }

    @EventHandler
    public void on(PaymentStatusChangedEvent event) {
        payments.findByAggregateId(event.getPaymentId()).ifPresent(view -> {
            view.setStatus(event.getStatus());
            if (event.getPaidAt() != null) {
                view.setPaidAt(event.getPaidAt());
            }
            payments.save(view);
        });
    }

    @EventHandler
    public void on(PaymentRefundedEvent event) {
        payments.findByAggregateId(event.getPaymentId()).ifPresent(view -> {
            view.setRefundedAmount(event.getRefundedTotal());
            view.setStatus(event.getStatus());
            payments.save(view);
            RefundView refund = new RefundView();
            refund.setPaymentId(view.getId());
            refund.setAmount(event.getAmount());
            refund.setReason(event.getReason());
            refund.setRefundDate(event.getRefundDate());
            refunds.save(refund);
        });
    }

    // ------------------------------------------------------------------ requêtes

    @QueryHandler
    public Optional<PaymentView> handle(Queries.GetPaymentByIdQuery query) {
        return payments.findById(query.getId());
    }

    @QueryHandler
    public QueryResults.PaymentList handle(Queries.GetPaymentsBySkierQuery query) {
        return new QueryResults.PaymentList(payments.findBySkierId(query.getSkierId()));
    }

    @QueryHandler
    public QueryResults.PaymentList handle(Queries.GetPaymentsBySubscriptionQuery query) {
        return new QueryResults.PaymentList(payments.findBySubscriptionId(query.getSubscriptionId()));
    }

    @QueryHandler
    public QueryResults.RefundList handle(Queries.GetRefundsQuery query) {
        return new QueryResults.RefundList(refunds.findByPaymentIdOrderByIdAsc(query.getPaymentId()));
    }

    @QueryHandler
    public BigDecimal handle(Queries.GetCollectedAmountQuery query) {
        BigDecimal sum = query.getMethod() == null
                ? payments.collectedAmount()
                : payments.collectedAmountByMethod(query.getMethod());
        return sum == null ? BigDecimal.ZERO : sum;
    }
}

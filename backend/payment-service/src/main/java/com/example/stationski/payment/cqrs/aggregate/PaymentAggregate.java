package com.example.stationski.payment.cqrs.aggregate;

import static org.axonframework.modelling.command.AggregateLifecycle.apply;

import com.example.stationski.common.Checks;
import com.example.stationski.payment.cqrs.command.ChangePaymentStatusCommand;
import com.example.stationski.payment.cqrs.command.RecordPaymentCommand;
import com.example.stationski.payment.cqrs.command.RefundPaymentCommand;
import com.example.stationski.payment.cqrs.event.PaymentRecordedEvent;
import com.example.stationski.payment.cqrs.event.PaymentRefundedEvent;
import com.example.stationski.payment.cqrs.event.PaymentStatusChangedEvent;
import com.example.stationski.payment.entities.PaymentStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.spring.stereotype.Aggregate;

/** Agrégat Payment (event sourcing) : traite les commandes et ne mute son état que par événements. */
@Aggregate
public class PaymentAggregate {

    @AggregateIdentifier
    private String paymentId;
    private PaymentStatus status;
    private BigDecimal amount;
    private BigDecimal refundedAmount = BigDecimal.ZERO;

    public PaymentAggregate() {
        // requis par Axon
    }

    @CommandHandler
    public PaymentAggregate(RecordPaymentCommand command) {
        Checks.money(command.getAmount());
        Checks.require(command.getAmount().signum() > 0 && command.getMethod() != null,
                "Montant strictement positif et moyen de paiement requis");
        apply(new PaymentRecordedEvent(command.getPaymentId(), command.getSkierId(), command.getSkierFirstName(),
                command.getSkierLastName(), command.getSubscriptionId(), command.getSubscriptionType(),
                command.getSubscriptionPrice(), command.getSubscriptionStart(), command.getSubscriptionEnd(),
                command.getAmount(), command.getMethod(), command.getTransactionReference(),
                command.getReceiptNumber(), command.getPaymentDate()));
    }

    @CommandHandler
    public void handle(ChangePaymentStatusCommand command) {
        Checks.require(command.getStatus() != null, "Statut requis");
        if (!PaymentRules.checkTransition(status, command.getStatus())) {
            return;   // déjà dans cet état : aucun événement
        }
        LocalDateTime paidAt = command.getStatus() == PaymentStatus.PAID ? now() : null;
        apply(new PaymentStatusChangedEvent(paymentId, command.getStatus(), paidAt));
    }

    @CommandHandler
    public void handle(RefundPaymentCommand command) {
        Checks.money(command.getAmount());
        Checks.require(command.getAmount().signum() > 0, "Remboursement strictement positif requis");
        Checks.text(command.getReason(), "Motif");
        BigDecimal total = PaymentRules.checkRefund(status, amount, refundedAmount, command.getAmount());
        apply(new PaymentRefundedEvent(paymentId, command.getAmount(), command.getReason(), now(), total,
                PaymentRules.statusAfterRefund(amount, total)));
    }

    @EventSourcingHandler
    public void on(PaymentRecordedEvent event) {
        this.paymentId = event.getPaymentId();
        this.amount = event.getAmount();
        this.status = PaymentStatus.PENDING;
        this.refundedAmount = BigDecimal.ZERO;
    }

    @EventSourcingHandler
    public void on(PaymentStatusChangedEvent event) {
        this.status = event.getStatus();
    }

    @EventSourcingHandler
    public void on(PaymentRefundedEvent event) {
        this.refundedAmount = event.getRefundedTotal();
        this.status = event.getStatus();
    }

    private static LocalDateTime now() {
        return LocalDateTime.now(ZoneId.systemDefault());
    }
}

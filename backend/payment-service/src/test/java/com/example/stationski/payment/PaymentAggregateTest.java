package com.example.stationski.payment;

import com.example.stationski.common.BusinessException;
import com.example.stationski.payment.cqrs.aggregate.PaymentAggregate;
import com.example.stationski.payment.cqrs.command.ChangePaymentStatusCommand;
import com.example.stationski.payment.cqrs.command.RecordPaymentCommand;
import com.example.stationski.payment.cqrs.command.RefundPaymentCommand;
import com.example.stationski.payment.cqrs.event.PaymentRecordedEvent;
import com.example.stationski.payment.cqrs.event.PaymentRefundedEvent;
import com.example.stationski.payment.cqrs.event.PaymentStatusChangedEvent;
import com.example.stationski.payment.entities.PaymentMethod;
import com.example.stationski.payment.entities.PaymentStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.axonframework.test.aggregate.AggregateTestFixture;
import org.axonframework.test.aggregate.FixtureConfiguration;
import org.axonframework.test.matchers.Matchers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Test "given / when / then" de l'agrégat avec axon-test (aucun Axon Server nécessaire). */
class PaymentAggregateTest {

    private static final String ID = "pay-1";
    private FixtureConfiguration<PaymentAggregate> fixture;

    @BeforeEach
    void setUp() {
        fixture = new AggregateTestFixture<>(PaymentAggregate.class);
    }

    private PaymentRecordedEvent recorded(String amount) {
        return new PaymentRecordedEvent(ID, 1L, "Alice", "Martin", 2L, "ANNUAL", 300f, LocalDate.of(2026, 1, 1),
                LocalDate.of(2027, 1, 1), new BigDecimal(amount), PaymentMethod.CARD, "REF-1", "SKI-1",
                LocalDateTime.of(2026, 1, 2, 10, 0));
    }

    @Test
    void recordPaymentEmitsEvent() {
        fixture.givenNoPriorActivity()
                .when(new RecordPaymentCommand(ID, 1L, "Alice", "Martin", 2L, "ANNUAL", 300f,
                        LocalDate.of(2026, 1, 1), LocalDate.of(2027, 1, 1), new BigDecimal("100.00"),
                        PaymentMethod.CARD, "REF-1", "SKI-1", LocalDateTime.of(2026, 1, 2, 10, 0)))
                .expectSuccessfulHandlerExecution()
                .expectEventsMatching(Matchers.payloadsMatching(Matchers.exactSequenceOf(Matchers.matches(
                                        p -> p instanceof PaymentRecordedEvent))));
    }

    @Test
    void zeroAmountIsRefused() {
        fixture.givenNoPriorActivity()
                .when(new RecordPaymentCommand(ID, 1L, "A", "B", 2L, "ANNUAL", 1f, null, null, BigDecimal.ZERO,
                        PaymentMethod.CASH, null, "SKI-2", LocalDateTime.now()))
                .expectException(BusinessException.class);
    }

    @Test
    void pendingPaymentCanBePaid() {
        fixture.given(recorded("100.00"))
                .when(new ChangePaymentStatusCommand(ID, PaymentStatus.PAID))
                .expectSuccessfulHandlerExecution()
                .expectEventsMatching(Matchers.payloadsMatching(Matchers.exactSequenceOf(Matchers.matches(
                                        p -> p instanceof PaymentStatusChangedEvent
                                                && ((PaymentStatusChangedEvent) p).getPaidAt() != null))));
    }

    @Test
    void paidPaymentCannotFail() {
        fixture.given(recorded("100.00"), new PaymentStatusChangedEvent(ID, PaymentStatus.PAID, LocalDateTime.now()))
                .when(new ChangePaymentStatusCommand(ID, PaymentStatus.FAILED))
                .expectException(BusinessException.class);
    }

    @Test
    void pendingPaymentIsNotRefundable() {
        fixture.given(recorded("100.00"))
                .when(new RefundPaymentCommand(ID, new BigDecimal("10.00"), "geste commercial"))
                .expectException(BusinessException.class);
    }

    @Test
    void partialThenFullRefund() {
        fixture.given(recorded("100.00"), new PaymentStatusChangedEvent(ID, PaymentStatus.PAID, LocalDateTime.now()),
                        new PaymentRefundedEvent(ID, new BigDecimal("40.00"), "x", LocalDateTime.now(),
                                new BigDecimal("40.00"), PaymentStatus.PARTIALLY_REFUNDED))
                .when(new RefundPaymentCommand(ID, new BigDecimal("60.00"), "solde"))
                .expectEventsMatching(Matchers.payloadsMatching(Matchers.exactSequenceOf(Matchers.matches(
                                        p -> p instanceof PaymentRefundedEvent
                                                && ((PaymentRefundedEvent) p).getStatus() == PaymentStatus.REFUNDED))));
    }

    @Test
    void refundAboveRemainingAmountIsRefused() {
        fixture.given(recorded("100.00"), new PaymentStatusChangedEvent(ID, PaymentStatus.PAID, LocalDateTime.now()))
                .when(new RefundPaymentCommand(ID, new BigDecimal("100.01"), "trop"))
                .expectException(BusinessException.class);
    }
}

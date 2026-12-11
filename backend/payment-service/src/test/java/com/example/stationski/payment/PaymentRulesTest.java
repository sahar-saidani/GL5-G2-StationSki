package com.example.stationski.payment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.example.stationski.common.BusinessException;
import com.example.stationski.payment.cqrs.aggregate.PaymentRules;
import com.example.stationski.payment.entities.PaymentStatus;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class PaymentRulesTest {

    @Test
    void pendingCanBecomePaidOrFailed() {
        assertTrue(PaymentRules.checkTransition(PaymentStatus.PENDING, PaymentStatus.PAID));
        assertTrue(PaymentRules.checkTransition(PaymentStatus.PENDING, PaymentStatus.FAILED));
    }

    @Test
    void sameStatusIsANoOp() {
        assertFalse(PaymentRules.checkTransition(PaymentStatus.PAID, PaymentStatus.PAID));
    }

    @Test
    void otherTransitionsAreRefused() {
        assertThrows(BusinessException.class,
                () -> PaymentRules.checkTransition(PaymentStatus.PAID, PaymentStatus.FAILED));
        assertThrows(BusinessException.class,
                () -> PaymentRules.checkTransition(PaymentStatus.PENDING, PaymentStatus.REFUNDED));
    }

    @Test
    void refundCannotExceedRemainingAmount() {
        BigDecimal total = PaymentRules.checkRefund(PaymentStatus.PAID, new BigDecimal("100.00"),
                BigDecimal.ZERO, new BigDecimal("40.00"));
        assertEquals(new BigDecimal("40.00"), total);
        assertThrows(BusinessException.class, () -> PaymentRules.checkRefund(PaymentStatus.PARTIALLY_REFUNDED,
                new BigDecimal("100.00"), new BigDecimal("40.00"), new BigDecimal("70.00")));
    }

    @Test
    void onlyCollectedPaymentsAreRefundable() {
        assertThrows(BusinessException.class, () -> PaymentRules.checkRefund(PaymentStatus.PENDING,
                new BigDecimal("10.00"), BigDecimal.ZERO, new BigDecimal("1.00")));
    }

    @Test
    void fullRefundMakesStatusRefunded() {
        assertEquals(PaymentStatus.REFUNDED,
                PaymentRules.statusAfterRefund(new BigDecimal("10.00"), new BigDecimal("10.00")));
        assertEquals(PaymentStatus.PARTIALLY_REFUNDED,
                PaymentRules.statusAfterRefund(new BigDecimal("10.00"), new BigDecimal("4.00")));
    }
}

package com.example.stationski.common;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class ChecksTest {

    @Test
    void idMustBePositive() {
        assertDoesNotThrow(() -> Checks.id(1L));
        assertThrows(BusinessException.class, () -> Checks.id(0L));
        assertThrows(BusinessException.class, () -> Checks.id(null));
    }

    @Test
    void moneyAcceptsTwoDecimalsAtMost() {
        assertDoesNotThrow(() -> Checks.money(new BigDecimal("12.50")));
        assertThrows(BusinessException.class, () -> Checks.money(new BigDecimal("12.555")));
        assertThrows(BusinessException.class, () -> Checks.money(new BigDecimal("-1.00")));
    }

    @Test
    void textIsRequired() {
        assertDoesNotThrow(() -> Checks.text("Alice", "Prénom"));
        assertThrows(BusinessException.class, () -> Checks.text("  ", "Prénom"));
    }
}

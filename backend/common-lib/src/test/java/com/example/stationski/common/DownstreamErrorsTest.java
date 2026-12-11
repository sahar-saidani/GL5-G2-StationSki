package com.example.stationski.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class DownstreamErrorsTest {

    @Test
    void clientErrorBecomesBusinessExceptionWithRemoteMessage() {
        RuntimeException original = new RuntimeException("boom");
        RuntimeException result = DownstreamErrors.translate(404,
                "{\"status\":404,\"message\":\"Skieur introuvable\"}", original);
        assertTrue(result instanceof BusinessException);
        assertEquals(HttpStatus.NOT_FOUND, ((BusinessException) result).getStatus());
        assertEquals("Skieur introuvable", result.getMessage());
    }

    @Test
    void serverErrorKeepsOriginalExceptionSoThatItCanBeRetried() {
        RuntimeException original = new RuntimeException("boom");
        assertSame(original, DownstreamErrors.translate(503, "", original));
    }

    @Test
    void fallbackKeepsBusinessErrorsAndOtherwiseAnswers503() {
        BusinessException business = BusinessException.conflict("déjà inscrit");
        assertSame(business, DownstreamErrors.unavailable("registration-service", business));
        BusinessException unavailable = DownstreamErrors.unavailable("registration-service", new RuntimeException());
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, unavailable.getStatus());
    }
}

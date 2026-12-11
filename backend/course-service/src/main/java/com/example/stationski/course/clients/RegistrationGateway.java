package com.example.stationski.course.clients;

import com.example.stationski.common.DownstreamErrors;
import feign.FeignException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import io.github.resilience4j.retry.annotation.Retry;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * Appels résilients vers registration-service : Retry (3 x, 500 ms) -> CircuitBreaker -> RateLimiter (5/s),
 * puis méthode de repli (503) si tout échoue. Les erreurs métier 4xx ne sont ni rejouées ni comptées.
 */
@Component
public class RegistrationGateway {
    private static final String NAME = "registration-service";
    private static final String EMPTY = "Réponse vide de registration-service";

    private final RegistrationClient client;

    public RegistrationGateway(RegistrationClient client) {
        this.client = client;
    }

    @Retry(name = NAME, fallbackMethod = "boolFallback")
    @CircuitBreaker(name = NAME)
    @RateLimiter(name = NAME)
    public boolean courseHasRegistrations(Long courseId) {
        try {
            return answer(client.courseHasRegistrations(courseId));
        } catch (FeignException e) {
            throw DownstreamErrors.translate(e.status(), e.contentUTF8(), e);
        }
    }

    @Retry(name = NAME, fallbackMethod = "boolFallback")
    @CircuitBreaker(name = NAME)
    @RateLimiter(name = NAME)
    public boolean slotHasRegistrations(Long slotId) {
        try {
            return answer(client.slotHasRegistrations(slotId));
        } catch (FeignException e) {
            throw DownstreamErrors.translate(e.status(), e.contentUTF8(), e);
        }
    }

    public boolean boolFallback(Long id, Throwable cause) {
        throw DownstreamErrors.unavailable(NAME, cause);
    }

    @Retry(name = NAME, fallbackMethod = "listFallback")
    @CircuitBreaker(name = NAME)
    @RateLimiter(name = NAME)
    public List<Map<String, Object>> registrationsOfCourse(Long courseId) {
        try {
            List<Map<String, Object>> rows = client.registrationsOfCourse(courseId);
            if (rows == null) {
                throw new IllegalStateException(EMPTY);
            }
            return rows;
        } catch (FeignException e) {
            throw DownstreamErrors.translate(e.status(), e.contentUTF8(), e);
        }
    }

    public List<Map<String, Object>> listFallback(Long courseId, Throwable cause) {
        throw DownstreamErrors.unavailable(NAME, cause);
    }

    @Retry(name = NAME, fallbackMethod = "countFallback")
    @CircuitBreaker(name = NAME)
    @RateLimiter(name = NAME)
    public long participantsOfCourse(Long courseId) {
        try {
            Long count = client.participantsOfCourse(courseId);
            if (count == null) {
                throw new IllegalStateException(EMPTY);
            }
            return count;
        } catch (FeignException e) {
            throw DownstreamErrors.translate(e.status(), e.contentUTF8(), e);
        }
    }

    public long countFallback(Long courseId, Throwable cause) {
        throw DownstreamErrors.unavailable(NAME, cause);
    }

    /** Idempotent (marque "annulé") : rejouable. */
    @Retry(name = NAME, fallbackMethod = "voidFallback")
    @CircuitBreaker(name = NAME)
    @RateLimiter(name = NAME)
    public void cancelAllForSlot(Long slotId) {
        try {
            client.cancelAllForSlot(slotId);
        } catch (FeignException e) {
            throw DownstreamErrors.translate(e.status(), e.contentUTF8(), e);
        }
    }

    public void voidFallback(Long slotId, Throwable cause) {
        throw DownstreamErrors.unavailable(NAME, cause);
    }

    private static boolean answer(Boolean value) {
        if (value == null) {
            throw new IllegalStateException(EMPTY);
        }
        return value;
    }
}

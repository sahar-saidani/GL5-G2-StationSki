package com.example.stationski.skier.clients;

import com.example.stationski.common.DownstreamErrors;
import feign.FeignException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import io.github.resilience4j.retry.annotation.Retry;
import org.springframework.stereotype.Component;

/**
 * Appels résilients vers registration-service.
 * Ordre appliqué par Resilience4j : Retry( CircuitBreaker( RateLimiter( appel ) ) ), puis fallback.
 */
@Component
public class RegistrationGateway {
    private static final String NAME = "registration-service";

    private final RegistrationClient client;

    public RegistrationGateway(RegistrationClient client) {
        this.client = client;
    }

    @Retry(name = NAME, fallbackMethod = "hasRegistrationsFallback")
    @CircuitBreaker(name = NAME)
    @RateLimiter(name = NAME)
    public boolean hasRegistrations(Long skierId) {
        try {
            Boolean answer = client.skierHasRegistrations(skierId);
            if (answer == null) {
                // réponse incorrecte : traitée comme une défaillance (rejouée puis fallback)
                throw new IllegalStateException("Réponse vide de registration-service");
            }
            return answer;
        } catch (FeignException e) {
            throw DownstreamErrors.translate(e.status(), e.contentUTF8(), e);
        }
    }

    /** Échec fermé : si on ne peut pas vérifier l'historique, on refuse la suppression (503). */
    public boolean hasRegistrationsFallback(Long skierId, Throwable cause) {
        throw DownstreamErrors.unavailable(NAME, cause);
    }

    /**
     * Opération non idempotente : pas de Retry (un rejeu pourrait inscrire deux fois),
     * mais Circuit Breaker + Rate Limiter + fallback.
     */
    @CircuitBreaker(name = NAME, fallbackMethod = "registerFallback")
    @RateLimiter(name = NAME)
    public void registerOnNextSlot(Long skierId, Long courseId) {
        try {
            client.registerOnNextSlot(skierId, courseId);
        } catch (FeignException e) {
            throw DownstreamErrors.translate(e.status(), e.contentUTF8(), e);
        }
    }

    public void registerFallback(Long skierId, Long courseId, Throwable cause) {
        throw DownstreamErrors.unavailable(NAME, cause);
    }
}

package com.example.stationski.skier.clients;

import com.example.stationski.common.DownstreamErrors;
import feign.FeignException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import io.github.resilience4j.retry.annotation.Retry;
import org.springframework.stereotype.Component;

/** Appels résilients vers payment-service (lecture seule, donc rejouables). */
@Component
public class PaymentGateway {
    private static final String NAME = "payment-service";

    private final PaymentClient client;

    public PaymentGateway(PaymentClient client) {
        this.client = client;
    }

    @Retry(name = NAME, fallbackMethod = "skierFallback")
    @CircuitBreaker(name = NAME)
    @RateLimiter(name = NAME)
    public boolean hasPaymentsForSkier(Long skierId) {
        try {
            return requireAnswer(client.skierHasPayments(skierId));
        } catch (FeignException e) {
            throw DownstreamErrors.translate(e.status(), e.contentUTF8(), e);
        }
    }

    public boolean skierFallback(Long skierId, Throwable cause) {
        throw DownstreamErrors.unavailable(NAME, cause);
    }

    @Retry(name = NAME, fallbackMethod = "subscriptionFallback")
    @CircuitBreaker(name = NAME)
    @RateLimiter(name = NAME)
    public boolean hasPaymentsForSubscription(Long subscriptionId) {
        try {
            return requireAnswer(client.subscriptionHasPayments(subscriptionId));
        } catch (FeignException e) {
            throw DownstreamErrors.translate(e.status(), e.contentUTF8(), e);
        }
    }

    public boolean subscriptionFallback(Long subscriptionId, Throwable cause) {
        throw DownstreamErrors.unavailable(NAME, cause);
    }

    private static boolean requireAnswer(Boolean answer) {
        if (answer == null) {
            throw new IllegalStateException("Réponse vide de payment-service");
        }
        return answer;
    }
}

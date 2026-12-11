package com.example.stationski.payment.clients;

import com.example.stationski.common.DownstreamErrors;
import com.example.stationski.payment.dto.SkierSnapshot;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import io.github.resilience4j.retry.annotation.Retry;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestTemplate;

/**
 * Appels vers skier-service via un RestTemplate @LoadBalanced (TP4) protégés par Resilience4j :
 * Retry (3 x, 500 ms) -> CircuitBreaker -> RateLimiter (5/s), puis méthode de repli.
 */
@Component
public class SkierGateway {
    private static final String NAME = "skier-service";

    private final RestTemplate restTemplate;
    private final String baseUrl;

    public SkierGateway(RestTemplate restTemplate,
                        @Value("${stationski.clients.skier-service.url:http://skier-service}") String baseUrl) {
        this.restTemplate = restTemplate;
        this.baseUrl = baseUrl;
    }

    @Retry(name = NAME, fallbackMethod = "skierFallback")
    @CircuitBreaker(name = NAME)
    @RateLimiter(name = NAME)
    public SkierSnapshot getSkier(Long id) {
        try {
            SkierSnapshot skier = restTemplate.getForObject(baseUrl + "/skier/get/{id}", SkierSnapshot.class, id);
            if (skier == null || skier.getNumSkier() == null) {
                // réponse incorrecte / corrompue : défaillance rejouable, puis repli
                throw new IllegalStateException("Réponse invalide de skier-service");
            }
            return skier;
        } catch (HttpStatusCodeException e) {
            throw DownstreamErrors.translate(e.getStatusCode().value(), e.getResponseBodyAsString(), e);
        }
    }

    public SkierSnapshot skierFallback(Long id, Throwable cause) {
        throw DownstreamErrors.unavailable(NAME, cause);
    }

    @Retry(name = NAME, fallbackMethod = "subscriptionFallback")
    @CircuitBreaker(name = NAME)
    @RateLimiter(name = NAME)
    public SkierSnapshot.SubscriptionSnapshot getSubscription(Long id) {
        try {
            SkierSnapshot.SubscriptionSnapshot sub = restTemplate.getForObject(
                    baseUrl + "/subscription/get/{id}", SkierSnapshot.SubscriptionSnapshot.class, id);
            if (sub == null || sub.getNumSub() == null) {
                throw new IllegalStateException("Réponse invalide de skier-service");
            }
            return sub;
        } catch (HttpStatusCodeException e) {
            throw DownstreamErrors.translate(e.getStatusCode().value(), e.getResponseBodyAsString(), e);
        }
    }

    public SkierSnapshot.SubscriptionSnapshot subscriptionFallback(Long id, Throwable cause) {
        throw DownstreamErrors.unavailable(NAME, cause);
    }
}

package com.example.stationski.registration.clients;

import com.example.stationski.common.DownstreamErrors;
import com.example.stationski.registration.dto.SkierView;
import feign.FeignException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import io.github.resilience4j.retry.annotation.Retry;
import org.springframework.stereotype.Component;

@Component
public class SkierGateway {
    private static final String NAME = "skier-service";

    private final SkierClient client;

    public SkierGateway(SkierClient client) {
        this.client = client;
    }

    @Retry(name = NAME, fallbackMethod = "fallback")
    @CircuitBreaker(name = NAME)
    @RateLimiter(name = NAME)
    public SkierView getSkier(Long id) {
        try {
            SkierView view = client.getSkier(id);
            if (view == null) {
                throw new IllegalStateException("Réponse vide de skier-service");
            }
            return view;
        } catch (FeignException e) {
            throw DownstreamErrors.translate(e.status(), e.contentUTF8(), e);
        }
    }

    public SkierView fallback(Long id, Throwable cause) {
        throw DownstreamErrors.unavailable(NAME, cause);
    }
}

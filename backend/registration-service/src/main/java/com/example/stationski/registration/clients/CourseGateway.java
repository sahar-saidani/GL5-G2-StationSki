package com.example.stationski.registration.clients;

import com.example.stationski.common.DownstreamErrors;
import com.example.stationski.registration.dto.SlotView;
import feign.FeignException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import io.github.resilience4j.retry.annotation.Retry;
import java.util.List;
import org.springframework.stereotype.Component;

/** Appels résilients vers course-service : Retry -> CircuitBreaker -> RateLimiter -> fallback (503). */
@Component
public class CourseGateway {
    private static final String NAME = "course-service";
    private static final String EMPTY = "Réponse vide de course-service";

    private final CourseClient client;

    public CourseGateway(CourseClient client) {
        this.client = client;
    }

    @Retry(name = NAME, fallbackMethod = "slotFallback")
    @CircuitBreaker(name = NAME)
    @RateLimiter(name = NAME)
    public SlotView getSlot(Long id) {
        try {
            return required(client.getSlot(id));
        } catch (FeignException e) {
            throw DownstreamErrors.translate(e.status(), e.contentUTF8(), e);
        }
    }

    public SlotView slotFallback(Long id, Throwable cause) {
        throw DownstreamErrors.unavailable(NAME, cause);
    }

    @Retry(name = NAME, fallbackMethod = "slotFallback")
    @CircuitBreaker(name = NAME)
    @RateLimiter(name = NAME)
    public SlotView nextSlot(Long courseId) {
        try {
            return required(client.nextSlot(courseId));
        } catch (FeignException e) {
            throw DownstreamErrors.translate(e.status(), e.contentUTF8(), e);
        }
    }

    /** Idempotent : fixer deux fois le même statut est sans effet, donc rejouable. */
    @Retry(name = NAME, fallbackMethod = "statusFallback")
    @CircuitBreaker(name = NAME)
    @RateLimiter(name = NAME)
    public void changeSlotStatus(Long id, String status) {
        try {
            client.changeSlotStatus(id, status);
        } catch (FeignException e) {
            throw DownstreamErrors.translate(e.status(), e.contentUTF8(), e);
        }
    }

    public void statusFallback(Long id, String status, Throwable cause) {
        throw DownstreamErrors.unavailable(NAME, cause);
    }

    @Retry(name = NAME, fallbackMethod = "courseIdsFallback")
    @CircuitBreaker(name = NAME)
    @RateLimiter(name = NAME)
    public List<Long> courseIdsOfInstructor(Long instructorId, String support) {
        try {
            List<Long> ids = client.courseIdsOfInstructor(instructorId, support);
            if (ids == null) {
                throw new IllegalStateException(EMPTY);
            }
            return ids;
        } catch (FeignException e) {
            throw DownstreamErrors.translate(e.status(), e.contentUTF8(), e);
        }
    }

    public List<Long> courseIdsFallback(Long instructorId, String support, Throwable cause) {
        throw DownstreamErrors.unavailable(NAME, cause);
    }

    @Retry(name = NAME, fallbackMethod = "courseFallback")
    @CircuitBreaker(name = NAME)
    @RateLimiter(name = NAME)
    public void requireCourse(Long id) {
        try {
            client.getCourse(id);
        } catch (FeignException e) {
            throw DownstreamErrors.translate(e.status(), e.contentUTF8(), e);
        }
    }

    public void courseFallback(Long id, Throwable cause) {
        throw DownstreamErrors.unavailable(NAME, cause);
    }

    private static SlotView required(SlotView view) {
        if (view == null) {
            throw new IllegalStateException(EMPTY);
        }
        return view;
    }
}

package com.example.stationski.skier.clients;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

/** Client Feign (équilibré par Spring Cloud LoadBalancer) vers registration-service. */
@FeignClient(name = "registration-service", contextId = "registrationClient",
        url = "${stationski.clients.registration-service.url:}")
public interface RegistrationClient {

    @GetMapping("/registration/internal/skier/{id}/exists")
    Boolean skierHasRegistrations(@PathVariable("id") Long skierId);

    @PostMapping("/registration/internal/skier/{skierId}/course/{courseId}/auto")
    void registerOnNextSlot(@PathVariable("skierId") Long skierId, @PathVariable("courseId") Long courseId);
}

package com.example.stationski.course.clients;

import java.util.List;
import java.util.Map;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;

@FeignClient(name = "registration-service", contextId = "registrationClient",
        url = "${stationski.clients.registration-service.url:}")
public interface RegistrationClient {

    @GetMapping("/registration/internal/course/{id}/exists")
    Boolean courseHasRegistrations(@PathVariable("id") Long courseId);

    @GetMapping("/registration/internal/slot/{id}/exists")
    Boolean slotHasRegistrations(@PathVariable("id") Long slotId);

    @GetMapping("/registration/internal/course/{id}")
    List<Map<String, Object>> registrationsOfCourse(@PathVariable("id") Long courseId);

    @GetMapping("/registration/internal/course/{id}/participants/count")
    Long participantsOfCourse(@PathVariable("id") Long courseId);

    @PutMapping("/registration/internal/slot/{id}/cancel-all")
    void cancelAllForSlot(@PathVariable("id") Long slotId);
}

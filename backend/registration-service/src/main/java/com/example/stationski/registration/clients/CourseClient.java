package com.example.stationski.registration.clients;

import com.example.stationski.registration.dto.SlotView;
import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "course-service", contextId = "courseClient", url = "${stationski.clients.course-service.url:}")
public interface CourseClient {

    @GetMapping("/planning/slots/{id}")
    SlotView getSlot(@PathVariable("id") Long id);

    @GetMapping("/planning/internal/courses/{courseId}/next-slot")
    SlotView nextSlot(@PathVariable("courseId") Long courseId);

    @PutMapping("/planning/internal/slots/{id}/status")
    SlotView changeSlotStatus(@PathVariable("id") Long id, @RequestParam("value") String value);

    @GetMapping("/instructor/internal/{id}/course-ids")
    List<Long> courseIdsOfInstructor(@PathVariable("id") Long instructorId, @RequestParam("support") String support);

    @GetMapping("/course/get/{id}")
    Object getCourse(@PathVariable("id") Long id);
}

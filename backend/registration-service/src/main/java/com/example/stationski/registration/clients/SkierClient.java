package com.example.stationski.registration.clients;

import com.example.stationski.registration.dto.SkierView;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "skier-service", contextId = "skierClient", url = "${stationski.clients.skier-service.url:}")
public interface SkierClient {
    @GetMapping("/skier/get/{id}")
    SkierView getSkier(@PathVariable("id") Long id);
}

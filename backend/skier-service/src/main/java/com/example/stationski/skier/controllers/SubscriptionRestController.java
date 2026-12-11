package com.example.stationski.skier.controllers;

import com.example.stationski.skier.dto.Requests;
import com.example.stationski.skier.entities.Subscription;
import com.example.stationski.skier.entities.TypeSubscription;
import com.example.stationski.skier.services.ISubscriptionServices;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Abonnements")
@RestController
@RequestMapping("/subscription")
@RequiredArgsConstructor
public class SubscriptionRestController {

    private final ISubscriptionServices subscriptionServices;

    @DeleteMapping("/delete/{id}")
    public void delete(@PathVariable Long id) {
        subscriptionServices.removeSubscription(id);
    }

    @GetMapping("/{id}/status")
    public String status(@PathVariable Long id,
                         @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate asOf) {
        return subscriptionServices.status(id, asOf);
    }

    @Operation(description = "Add Subscription")
    @PostMapping("/add")
    public Subscription addSubscription(@RequestBody Requests.SubscriptionInput input) {
        return subscriptionServices.addSubscription(input.toEntity());
    }

    @Operation(description = "Retrieve Subscription by Id")
    @GetMapping("/get/{id-subscription}")
    public Subscription getById(@PathVariable("id-subscription") Long numSubscription) {
        return subscriptionServices.retrieveSubscriptionById(numSubscription);
    }

    @Operation(description = "Retrieve Subscriptions by Type")
    @GetMapping("/all/{typeSub}")
    public Set<Subscription> getSubscriptionsByType(@PathVariable("typeSub") TypeSubscription typeSubscription) {
        return subscriptionServices.getSubscriptionByType(typeSubscription);
    }

    @Operation(description = "Update Subscription")
    @PutMapping("/update")
    public Subscription updateSubscription(@RequestBody Requests.SubscriptionInput input) {
        return subscriptionServices.updateSubscription(input.toEntity());
    }

    @Operation(description = "Retrieve Subscriptions created between two dates")
    @GetMapping("/all/{date1}/{date2}")
    public List<Subscription> getSubscriptionsByDates(
            @PathVariable("date1") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @PathVariable("date2") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return subscriptionServices.retrieveSubscriptionsByDates(startDate, endDate);
    }
}

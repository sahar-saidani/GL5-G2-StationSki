package com.example.stationski.skier.clients;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/** Client Feign vers payment-service. */
@FeignClient(name = "payment-service", contextId = "paymentClient",
        url = "${stationski.clients.payment-service.url:}")
public interface PaymentClient {

    @GetMapping("/payments/internal/skier/{id}/exists")
    Boolean skierHasPayments(@PathVariable("id") Long skierId);

    @GetMapping("/payments/internal/subscription/{id}/exists")
    Boolean subscriptionHasPayments(@PathVariable("id") Long subscriptionId);
}

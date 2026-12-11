package com.example.stationski.payment.controllers;

import com.example.stationski.payment.services.PaymentService;
import io.swagger.v3.oas.annotations.Hidden;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Réservé aux autres microservices (la gateway bloque /payments/internal/**). */
@Hidden
@RestController
@RequestMapping("/payments/internal")
@RequiredArgsConstructor
public class InternalPaymentController {

    private final PaymentService service;

    @GetMapping("/skier/{id}/exists")
    public boolean skierHasPayments(@PathVariable Long id) {
        return service.skierHasPayments(id);
    }

    @GetMapping("/subscription/{id}/exists")
    public boolean subscriptionHasPayments(@PathVariable Long id) {
        return service.subscriptionHasPayments(id);
    }
}

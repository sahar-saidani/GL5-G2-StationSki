package com.example.stationski.payment.controllers;

import com.example.stationski.payment.dto.PaymentReceipt;
import com.example.stationski.payment.dto.PaymentResponse;
import com.example.stationski.payment.entities.PaymentMethod;
import com.example.stationski.payment.entities.RefundView;
import com.example.stationski.payment.services.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.math.BigDecimal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Côté REQUÊTES de CQRS : chaque endpoint envoie une requête Axon traitée par la projection. */
@Tag(name = "Paiements - requêtes (CQRS)")
@RestController
@RequestMapping("/payments")
@RequiredArgsConstructor
public class PaymentQueryController {

    private final PaymentService service;

    @Operation(summary = "Consulter un paiement (GetPaymentByIdQuery)")
    @GetMapping("/{id}")
    public PaymentResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @Operation(summary = "Paiements d'un skieur")
    @GetMapping("/skier/{skierId}")
    public List<PaymentResponse> bySkier(@PathVariable Long skierId) {
        return service.bySkier(skierId);
    }

    @Operation(summary = "Paiements d'un abonnement")
    @GetMapping("/subscription/{subscriptionId}")
    public List<PaymentResponse> bySubscription(@PathVariable Long subscriptionId) {
        return service.bySubscription(subscriptionId);
    }

    @Operation(summary = "Historique des remboursements d'un paiement")
    @GetMapping("/{id}/refunds")
    public List<RefundView> refunds(@PathVariable Long id) {
        return service.refunds(id);
    }

    @Operation(summary = "Données du reçu, avec statut et remboursements")
    @GetMapping("/{id}/receipt")
    public PaymentReceipt receipt(@PathVariable Long id) {
        return service.receipt(id);
    }

    @Operation(summary = "Montant net encaissé, éventuellement par moyen de paiement")
    @GetMapping("/stats/collected")
    public BigDecimal collected(@RequestParam(required = false) PaymentMethod method) {
        return service.collectedAmount(method);
    }
}

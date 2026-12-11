package com.example.stationski.payment.controllers;

import com.example.stationski.payment.dto.PaymentResponse;
import com.example.stationski.payment.dto.Requests;
import com.example.stationski.payment.entities.RefundView;
import com.example.stationski.payment.services.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Côté COMMANDES de CQRS : chaque endpoint envoie une commande Axon. */
@Tag(name = "Paiements - commandes (CQRS)")
@RestController
@RequestMapping("/payments")
@RequiredArgsConstructor
public class PaymentCommandController {

    private final PaymentService service;

    @Operation(summary = "Enregistrer un paiement au statut PENDING (RecordPaymentCommand)")
    @PostMapping
    public PaymentResponse recordPayment(@RequestBody Requests.PaymentInput input) {
        return service.recordPayment(input);
    }

    @Operation(summary = "Confirmer ou déclarer l'échec d'un paiement en attente (ChangePaymentStatusCommand)")
    @PutMapping("/{id}/status")
    public PaymentResponse status(@PathVariable Long id, @RequestBody Requests.PaymentState input) {
        return service.changeStatus(id, input);
    }

    @Operation(summary = "Enregistrer un remboursement partiel ou total (RefundPaymentCommand)")
    @PostMapping("/{id}/refunds")
    public RefundView refund(@PathVariable Long id, @RequestBody Requests.RefundInput input) {
        return service.refund(id, input);
    }
}

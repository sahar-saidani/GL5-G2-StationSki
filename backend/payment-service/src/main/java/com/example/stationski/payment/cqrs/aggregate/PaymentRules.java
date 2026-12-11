package com.example.stationski.payment.cqrs.aggregate;

import com.example.stationski.common.BusinessException;
import com.example.stationski.payment.entities.PaymentStatus;
import java.math.BigDecimal;

/**
 * Règles métier du paiement (identiques à celles du monolithe). Utilisées par l'agrégat (source de vérité)
 * et par la couche service (pré-validation pour répondre avec le bon code HTTP sans passer par le bus).
 */
public final class PaymentRules {
    private PaymentRules() { }

    /** @return true si la transition est effective, false si le statut est déjà celui demandé (sans effet). */
    public static boolean checkTransition(PaymentStatus current, PaymentStatus target) {
        if (current == target) {
            return false;
        }
        if (current != PaymentStatus.PENDING || (target != PaymentStatus.PAID && target != PaymentStatus.FAILED)) {
            throw BusinessException.conflict(
                    "Transitions autorisées : PENDING vers PAID ou FAILED ; remboursement via /refunds");
        }
        return true;
    }

    /** @return le nouveau total remboursé. */
    public static BigDecimal checkRefund(PaymentStatus status, BigDecimal paidAmount, BigDecimal alreadyRefunded,
                                         BigDecimal refund) {
        if (status != PaymentStatus.PAID && status != PaymentStatus.PARTIALLY_REFUNDED) {
            throw BusinessException.conflict("Seul un paiement encaissé et non totalement remboursé est remboursable");
        }
        BigDecimal total = alreadyRefunded.add(refund);
        if (total.compareTo(paidAmount) > 0) {
            throw BusinessException.conflict("Remboursement supérieur au montant restant");
        }
        return total;
    }

    public static PaymentStatus statusAfterRefund(BigDecimal paidAmount, BigDecimal refundedTotal) {
        return refundedTotal.compareTo(paidAmount) == 0 ? PaymentStatus.REFUNDED : PaymentStatus.PARTIALLY_REFUNDED;
    }
}

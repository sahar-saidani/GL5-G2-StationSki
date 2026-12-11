package com.example.stationski.payment.repositories;

import com.example.stationski.payment.entities.PaymentMethod;
import com.example.stationski.payment.entities.PaymentView;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface PaymentViewRepository extends JpaRepository<PaymentView, Long> {
    Optional<PaymentView> findByAggregateId(String aggregateId);

    List<PaymentView> findBySkierId(Long skierId);

    List<PaymentView> findBySubscriptionId(Long subscriptionId);

    boolean existsBySkierId(Long skierId);

    boolean existsBySubscriptionId(Long subscriptionId);

    boolean existsByTransactionReference(String reference);

    /** Montant net encaissé (payé moins remboursé), tous moyens de paiement confondus. */
    @Query("select sum(p.amount - p.refundedAmount) from PaymentView p "
            + "where p.status in (com.example.stationski.payment.entities.PaymentStatus.PAID, "
            + "com.example.stationski.payment.entities.PaymentStatus.PARTIALLY_REFUNDED)")
    BigDecimal collectedAmount();

    @Query("select sum(p.amount - p.refundedAmount) from PaymentView p "
            + "where p.method = :method and p.status in ("
            + "com.example.stationski.payment.entities.PaymentStatus.PAID, "
            + "com.example.stationski.payment.entities.PaymentStatus.PARTIALLY_REFUNDED)")
    BigDecimal collectedAmountByMethod(@Param("method") PaymentMethod method);
}

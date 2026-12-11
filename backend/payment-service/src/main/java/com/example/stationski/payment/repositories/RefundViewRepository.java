package com.example.stationski.payment.repositories;

import com.example.stationski.payment.entities.RefundView;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface RefundViewRepository extends JpaRepository<RefundView, Long> {
    List<RefundView> findByPaymentIdOrderByIdAsc(Long paymentId);

    long countByPaymentId(Long paymentId);
}

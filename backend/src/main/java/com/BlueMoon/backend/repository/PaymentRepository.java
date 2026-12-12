package com.BlueMoon.backend.repository;

import com.BlueMoon.backend.model.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    Optional<Payment> findByReceiptNo(String receiptNo);
    List<Payment> findByChargeId(Long chargeId);
}
package com.BlueMoon.backend.repository;

import com.BlueMoon.backend.model.Payment;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    Optional<Payment> findByReceiptNo(String receiptNo);
    Optional<Payment> findByTransactionRef(String transactionRef);
    boolean existsByTransactionRef(String transactionRef);
    List<Payment> findByChargeId(Long chargeId);

    @Query("select p.charge.campaign.id from Payment p where p.id = :id")
    Optional<Long> findCampaignId(@Param("id") Long id);

    @Query("select coalesce(sum(p.amount), 0) from Payment p where p.charge.id = :chargeId and p.status in :statuses")
    BigDecimal sumForCharge(@Param("chargeId") Long chargeId, @Param("statuses") List<String> statuses);

    @Query("""
            select payment from Payment payment
            join fetch payment.charge charge join fetch charge.apartment join fetch payment.recordedBy
            where charge.campaign.id = :campaignId order by payment.id desc
            """)
    List<Payment> findForCampaign(@Param("campaignId") Long campaignId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select payment from Payment payment where payment.id = :id")
    Optional<Payment> findByIdForUpdate(@Param("id") Long id);
}

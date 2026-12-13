package com.BlueMoon.backend.repository;

import com.BlueMoon.backend.model.ApartmentCharge;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ApartmentChargeRepository extends JpaRepository<ApartmentCharge, Long> {
    Optional<ApartmentCharge> findByCampaignIdAndApartmentId(Long campaignId, Long apartmentId);
    long countByCampaignId(Long campaignId);

    @Query(value = """
            SELECT COUNT(*) FROM charge_items ci JOIN apartment_charges ac ON ac.id = ci.charge_id
              WHERE ac.campaign_id = :campaignId AND ci.billing_month IS NOT NULL
            """, nativeQuery = true)
    long countMonthlyBillingItems(@Param("campaignId") Long campaignId);

    @Modifying
    @Query("update ApartmentCharge charge set charge.dueDate = :dueDate where charge.campaign.id = :campaignId")
    void updateDueDate(@Param("campaignId") Long campaignId, @Param("dueDate") LocalDate dueDate);

    @Query("""
            select charge from ApartmentCharge charge join fetch charge.apartment apartment
            where charge.campaign.id = :campaignId order by apartment.apartmentCode
            """)
    List<ApartmentCharge> findByCampaignIdWithApartment(@Param("campaignId") Long campaignId);
}

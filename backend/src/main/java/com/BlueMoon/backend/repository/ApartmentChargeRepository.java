package com.BlueMoon.backend.repository;

import com.BlueMoon.backend.model.ApartmentCharge;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface ApartmentChargeRepository extends JpaRepository<ApartmentCharge, Long> {
    Optional<ApartmentCharge> findByCampaignIdAndApartmentId(Long campaignId, Long apartmentId);
    long countByCampaignId(Long campaignId);

    @Query("""
            select charge from ApartmentCharge charge join fetch charge.apartment apartment
            where charge.campaign.id = :campaignId order by apartment.apartmentCode
            """)
    List<ApartmentCharge> findByCampaignIdWithApartment(@Param("campaignId") Long campaignId);
}

package com.BlueMoon.backend.repository;

import com.BlueMoon.backend.model.ApartmentCharge;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ApartmentChargeRepository extends JpaRepository<ApartmentCharge, Long> {
    Optional<ApartmentCharge> findByCampaignIdAndApartmentId(Long campaignId, Long apartmentId);
    List<ApartmentCharge> findByCampaignId(Long campaignId);
}
package vn.bluemoon.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import vn.bluemoon.entity.ApartmentCharge;
import java.util.List;

public interface ApartmentChargeRepository extends JpaRepository<ApartmentCharge, Long> {
    long countByCampaignId(Long campaignId);

    @Query("select ch from ApartmentCharge ch join fetch ch.apartment a " +
           "where ch.campaign.id = :campaignId order by a.apartmentCode")
    List<ApartmentCharge> findByCampaignIdWithApartment(Long campaignId);
}

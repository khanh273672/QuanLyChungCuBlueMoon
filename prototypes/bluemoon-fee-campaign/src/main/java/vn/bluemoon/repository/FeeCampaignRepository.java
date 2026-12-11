package vn.bluemoon.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import vn.bluemoon.entity.FeeCampaign;
import java.util.List;
import java.util.Optional;

public interface FeeCampaignRepository extends JpaRepository<FeeCampaign, Long> {
    @Query("select c from FeeCampaign c join fetch c.feeType join fetch c.createdBy order by c.id desc")
    List<FeeCampaign> findAllWithDetails();

    @Query("select c from FeeCampaign c join fetch c.feeType join fetch c.createdBy where c.id = :id")
    Optional<FeeCampaign> findByIdWithDetails(Long id);
}

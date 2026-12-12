package com.BlueMoon.backend.repository;

import com.BlueMoon.backend.model.FeeCampaign;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface FeeCampaignRepository extends JpaRepository<FeeCampaign, Long> {
    List<FeeCampaign> findByStatus(String status);
}
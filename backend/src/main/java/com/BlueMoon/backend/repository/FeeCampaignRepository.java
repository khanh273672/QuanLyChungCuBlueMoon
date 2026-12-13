package com.BlueMoon.backend.repository;

import com.BlueMoon.backend.model.FeeCampaign;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface FeeCampaignRepository extends JpaRepository<FeeCampaign, Long> {
    @Query("select c from FeeCampaign c join fetch c.feeType order by c.id desc")
    List<FeeCampaign> findAllWithFeeType();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from FeeCampaign c where c.id = :id")
    Optional<FeeCampaign> findByIdForUpdate(@Param("id") Long id);

    boolean existsByFeeTypeId(Long feeTypeId);

    @Query("select distinct c.feeType.id from FeeCampaign c")
    Set<Long> findUsedFeeTypeIds();
}

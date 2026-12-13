package com.BlueMoon.backend.repository;

import com.BlueMoon.backend.model.FeeType;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface FeeTypeRepository extends JpaRepository<FeeType, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select feeType from FeeType feeType where feeType.id = :id")
    Optional<FeeType> findByIdForUpdate(@Param("id") Long id);
}

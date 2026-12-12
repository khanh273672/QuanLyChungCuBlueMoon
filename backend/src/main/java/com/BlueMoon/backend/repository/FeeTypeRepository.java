package com.BlueMoon.backend.repository;

import com.BlueMoon.backend.model.FeeType;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FeeTypeRepository extends JpaRepository<FeeType, Long> {
}
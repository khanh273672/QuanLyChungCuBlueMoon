package vn.bluemoon.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.bluemoon.entity.FeeType;

public interface FeeTypeRepository extends JpaRepository<FeeType, Long> {}

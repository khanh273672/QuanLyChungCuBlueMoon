package com.BlueMoon.backend.repository;

import com.BlueMoon.backend.model.Apartment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

public interface ApartmentRepository extends JpaRepository<Apartment, Long> {
    Optional<Apartment> findByApartmentCode(String apartmentCode);

    @Transactional
    @Modifying
    @Query("delete from Apartment a where a.id = :id")
    int deleteRecord(@Param("id") long id);
}

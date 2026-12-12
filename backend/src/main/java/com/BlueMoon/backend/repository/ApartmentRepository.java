package com.BlueMoon.backend.repository;

import com.BlueMoon.backend.model.Apartment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface ApartmentRepository extends JpaRepository<Apartment, Long> {
    Optional<Apartment> findByApartmentCode(String apartmentCode);
}
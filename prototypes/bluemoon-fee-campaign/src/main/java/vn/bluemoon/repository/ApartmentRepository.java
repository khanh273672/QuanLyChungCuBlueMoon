package vn.bluemoon.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.bluemoon.entity.Apartment;

public interface ApartmentRepository extends JpaRepository<Apartment, Long> {}

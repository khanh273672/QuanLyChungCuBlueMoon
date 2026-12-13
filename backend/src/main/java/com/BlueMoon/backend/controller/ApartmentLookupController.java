package com.BlueMoon.backend.controller;

import com.BlueMoon.backend.repository.ApartmentRepository;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class ApartmentLookupController {
    private final ApartmentRepository apartments;

    public ApartmentLookupController(ApartmentRepository apartments) {
        this.apartments = apartments;
    }

    @GetMapping("/api/admin/apartments")
    public List<ApartmentOption> list() {
        return apartments.findAll(Sort.by("apartmentCode")).stream()
                .map(apartment -> new ApartmentOption(apartment.getId(), apartment.getApartmentCode()))
                .toList();
    }

    public record ApartmentOption(Long id, String apartmentCode) {}
}

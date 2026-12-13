package com.BlueMoon.backend.controller;

import com.BlueMoon.backend.model.Apartment;
import com.BlueMoon.backend.repository.ApartmentRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/apartments")
public class ApartmentController {
    private final ApartmentRepository apartments;

    public ApartmentController(ApartmentRepository apartments) {
        this.apartments = apartments;
    }

    @GetMapping
    public List<ApartmentItem> list() {
        return apartments.findAll(Sort.by("apartmentCode")).stream().map(ApartmentItem::from).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApartmentItem create(@Valid @RequestBody ApartmentRequest request) {
        return save(new Apartment(), request);
    }

    @PutMapping("/{id}")
    public ApartmentItem update(@PathVariable long id, @Valid @RequestBody ApartmentRequest request) {
        Apartment apartment = apartments.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy căn hộ"));
        return save(apartment, request);
    }

    @DeleteMapping("/{id}")
    public Map<String, String> delete(@PathVariable long id) {
        try {
            if (apartments.deleteRecord(id) == 0) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy căn hộ");
            }
        } catch (DataIntegrityViolationException error) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Căn hộ còn liên kết với hồ sơ cư dân, xe hoặc khoản phải thu.", error);
        }
        return Map.of("message", "Đã xóa căn hộ");
    }

    private ApartmentItem save(Apartment apartment, ApartmentRequest request) {
        apartment.setApartmentCode(request.apartmentCode().strip());
        apartment.setFloor(request.floor());
        apartment.setArea(request.area());
        apartment.setStatus(request.status().name());
        try {
            return ApartmentItem.from(apartments.saveAndFlush(apartment));
        } catch (DataIntegrityViolationException error) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Mã căn hộ đã được sử dụng", error);
        }
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> apartmentError(ResponseStatusException error) {
        return ResponseEntity.status(error.getStatusCode()).body(Map.of("message", error.getReason()));
    }

    public enum ApartmentStatus { OCCUPIED, VACANT, RENT }

    public record ApartmentItem(Long id, String apartmentCode, Integer floor, BigDecimal area, String status) {
        static ApartmentItem from(Apartment apartment) {
            return new ApartmentItem(apartment.getId(), apartment.getApartmentCode(), apartment.getFloor(),
                    apartment.getArea(), apartment.getStatus());
        }
    }

    public record ApartmentRequest(@NotBlank @Size(max = 32) String apartmentCode, @NotNull Integer floor,
                                   @NotNull @Positive @Digits(integer = 8, fraction = 2) BigDecimal area,
                                   @NotNull ApartmentStatus status) {}
}

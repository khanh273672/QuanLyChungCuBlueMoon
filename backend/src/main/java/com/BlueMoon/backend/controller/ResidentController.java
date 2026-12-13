package com.BlueMoon.backend.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/residents")
public class ResidentController {
    private final JdbcTemplate jdbc;

    public ResidentController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping
    public List<ResidentItem> list() {
        return jdbc.query("""
                SELECT r.id, r.apartment_id, a.apartment_code, r.full_name, r.date_of_birth,
                       r.cccd, r.gender, r.relationship, r.residence_status, u.username
                FROM residents r
                JOIN apartments a ON a.id = r.apartment_id
                LEFT JOIN users u ON u.resident_id = r.id
                ORDER BY a.apartment_code, r.full_name, r.id
                """, (rs, row) -> new ResidentItem(
                rs.getLong("id"), rs.getLong("apartment_id"), rs.getString("apartment_code"),
                rs.getString("full_name"), rs.getObject("date_of_birth", LocalDate.class),
                rs.getString("cccd"), rs.getString("gender"), rs.getString("relationship"),
                rs.getString("residence_status"), rs.getString("username")));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, String> create(@Valid @RequestBody ResidentRequest request) {
        int inserted = jdbc.update("""
                INSERT INTO residents (apartment_id, full_name, date_of_birth, cccd, gender, relationship, residence_status)
                SELECT a.id, ?, ?, ?, ?, ?, ? FROM apartments a WHERE a.id = ?
                """, request.fullName().strip(), request.dateOfBirth(), request.cccd().strip(), request.gender().strip(),
                request.relationship().strip(), request.residenceStatus().name(), request.apartmentId());
        if (inserted == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy căn hộ được chọn");
        }
        return Map.of("message", "Đã thêm hồ sơ cư dân");
    }

    @PutMapping("/{id}")
    public Map<String, String> update(@PathVariable long id, @Valid @RequestBody ResidentRequest request) {
        int updated = jdbc.update("""
                UPDATE residents
                SET apartment_id = ?, full_name = ?, date_of_birth = ?, cccd = ?, gender = ?,
                    relationship = ?, residence_status = ?
                WHERE id = ? AND EXISTS (SELECT 1 FROM apartments WHERE id = ?)
                """, request.apartmentId(), request.fullName().strip(), request.dateOfBirth(), request.cccd().strip(),
                request.gender().strip(), request.relationship().strip(), request.residenceStatus().name(),
                id, request.apartmentId());
        if (updated == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy hồ sơ cư dân hoặc căn hộ được chọn");
        }
        return Map.of("message", "Đã cập nhật hồ sơ cư dân");
    }

    @ExceptionHandler(DuplicateKeyException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public Map<String, String> duplicateCccd() {
        return Map.of("message", "Số CCCD đã được sử dụng cho hồ sơ cư dân khác.");
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> residentError(ResponseStatusException error) {
        return ResponseEntity.status(error.getStatusCode()).body(Map.of("message", error.getReason()));
    }

    public enum ResidenceStatus { PERMANENT, TEMPORARY, ABSENT }

    public record ResidentItem(long id, long apartmentId, String apartmentCode, String fullName, LocalDate dateOfBirth,
                               String cccd, String gender, String relationship, String residenceStatus, String username) {}

    public record ResidentRequest(@NotNull @Positive Long apartmentId,
                                  @NotBlank @Size(max = 150) String fullName,
                                  @NotNull @PastOrPresent LocalDate dateOfBirth,
                                  @NotBlank @Size(max = 32) String cccd,
                                  @NotBlank @Size(max = 32) String gender,
                                  @NotBlank @Size(max = 64) String relationship,
                                  @NotNull ResidenceStatus residenceStatus) {}
}

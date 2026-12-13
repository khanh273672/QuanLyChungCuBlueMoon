package com.BlueMoon.backend.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/resident-links")
public class ResidentLinkController {
    private final JdbcTemplate jdbc;

    public ResidentLinkController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping
    public LinkOptions options() {
        var accounts = jdbc.query("""
                SELECT username, full_name FROM users
                WHERE role = 'RESIDENT' AND status = 'ACTIVE' AND resident_id IS NULL
                ORDER BY username
                """, (rs, row) -> new UnlinkedAccount(rs.getString("username"), rs.getString("full_name")));
        var residents = jdbc.query("""
                SELECT r.id, r.full_name, a.apartment_code
                FROM residents r
                JOIN apartments a ON a.id = r.apartment_id
                LEFT JOIN users u ON u.resident_id = r.id
                WHERE u.id IS NULL
                ORDER BY a.apartment_code, r.id
                """, (rs, row) -> new UnlinkedResident(rs.getLong("id"), rs.getString("full_name"),
                rs.getString("apartment_code")));
        return new LinkOptions(accounts, residents);
    }

    @PostMapping
    public ResponseEntity<Map<String, String>> link(@Valid @RequestBody LinkRequest request) {
        try {
            int updated = jdbc.update("""
                    UPDATE users
                    SET resident_id = ?
                    WHERE username = ? AND role = 'RESIDENT' AND status = 'ACTIVE' AND resident_id IS NULL
                      AND EXISTS (SELECT 1 FROM residents WHERE id = ?)
                    """, request.residentId(), request.username().trim(), request.residentId());
            if (updated == 1) {
                return ResponseEntity.ok(Map.of("message", "Đã liên kết tài khoản với căn hộ"));
            }
        } catch (DataIntegrityViolationException error) {
            // The resident may have just been assigned by another administrator.
        }
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("message", "Tài khoản hoặc hồ sơ cư dân không còn khả dụng để liên kết"));
    }

    public record UnlinkedAccount(String username, String fullName) {}
    public record UnlinkedResident(long id, String fullName, String apartmentCode) {}
    public record LinkOptions(List<UnlinkedAccount> accounts, List<UnlinkedResident> residents) {}
    public record LinkRequest(@NotBlank String username, @NotNull @Positive Long residentId) {}
}

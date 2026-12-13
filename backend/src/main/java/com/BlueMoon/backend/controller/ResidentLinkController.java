package com.BlueMoon.backend.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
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
        var linkedAccounts = jdbc.query("""
                SELECT u.username, u.full_name, r.id, r.full_name AS resident_name, a.apartment_code
                FROM users u
                JOIN residents r ON r.id = u.resident_id
                JOIN apartments a ON a.id = r.apartment_id
                WHERE u.role = 'RESIDENT' AND u.status = 'ACTIVE'
                ORDER BY u.username
                """, (rs, row) -> new LinkedAccount(rs.getString("username"), rs.getString("full_name"),
                rs.getLong("id"), rs.getString("resident_name"), rs.getString("apartment_code")));
        return new LinkOptions(accounts, residents, linkedAccounts);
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

    @PutMapping
    public ResponseEntity<Map<String, String>> relink(@Valid @RequestBody RelinkRequest request) {
        try {
            int updated = jdbc.update("""
                    UPDATE users
                    SET resident_id = ?
                    WHERE username = ? AND role = 'RESIDENT' AND status = 'ACTIVE' AND resident_id = ?
                      AND EXISTS (SELECT 1 FROM residents WHERE id = ?)
                    """, request.residentId(), request.username().strip(), request.expectedResidentId(),
                    request.residentId());
            if (updated == 1) {
                return ResponseEntity.ok(Map.of("message", "Đã cập nhật liên kết tài khoản"));
            }
        } catch (DataIntegrityViolationException error) {
            // A resident profile can be linked to a single account.
        }
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("message",
                "Liên kết đã thay đổi hoặc hồ sơ đã có tài khoản. Hãy làm mới danh sách và thử lại"));
    }

    public record UnlinkedAccount(String username, String fullName) {}
    public record UnlinkedResident(long id, String fullName, String apartmentCode) {}
    public record LinkedAccount(String username, String fullName, long residentId, String residentName,
                                String apartmentCode) {}
    public record LinkOptions(List<UnlinkedAccount> accounts, List<UnlinkedResident> residents,
                              List<LinkedAccount> linkedAccounts) {}
    public record LinkRequest(@NotBlank @Size(max = 64) String username, @NotNull @Positive Long residentId) {}
    public record RelinkRequest(@NotBlank @Size(max = 64) String username, @NotNull @Positive Long expectedResidentId,
                                @NotNull @Positive Long residentId) {}
}

package com.BlueMoon.backend.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/residence-changes")
public class ResidenceChangeController {
    private final JdbcTemplate jdbc;

    public ResidenceChangeController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping
    public List<ResidenceChangeItem> list() {
        return jdbc.query("""
                SELECT rc.id, rc.resident_id, r.full_name, a.apartment_code, rc.change_type,
                       rc.start_date, rc.end_date, rc.reason, u.full_name AS approved_by_name
                FROM residence_changes rc
                JOIN residents r ON r.id = rc.resident_id
                JOIN apartments a ON a.id = r.apartment_id
                LEFT JOIN users u ON u.id = rc.approved_by
                ORDER BY rc.start_date DESC, rc.id DESC
                """, (rs, row) -> new ResidenceChangeItem(
                rs.getLong("id"), rs.getLong("resident_id"), rs.getString("full_name"),
                rs.getString("apartment_code"), rs.getString("change_type"),
                rs.getObject("start_date", LocalDate.class), rs.getObject("end_date", LocalDate.class),
                rs.getString("reason"), rs.getString("approved_by_name")));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, String> create(@Valid @RequestBody ChangeRequest request, Principal principal) {
        validateDates(request);
        int inserted = jdbc.update("""
                INSERT INTO residence_changes (resident_id, approved_by, change_type, start_date, end_date, reason)
                SELECT r.id, u.id, ?, ?, ?, ?
                FROM residents r JOIN users u ON u.username = ?
                WHERE r.id = ?
                """, request.changeType().name(), request.startDate(), request.endDate(), request.reason().strip(),
                principal.getName(), request.residentId());
        if (inserted == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy hồ sơ cư dân được chọn.");
        }
        return Map.of("message", "Đã ghi nhận biến động cư trú.");
    }

    @PutMapping("/{id}")
    public Map<String, String> update(@PathVariable long id, @Valid @RequestBody ChangeRequest request,
                                      Principal principal) {
        validateDates(request);
        int updated = jdbc.update("""
                UPDATE residence_changes rc
                JOIN residents r ON r.id = ?
                JOIN users u ON u.username = ?
                SET rc.resident_id = r.id, rc.approved_by = u.id, rc.change_type = ?,
                    rc.start_date = ?, rc.end_date = ?, rc.reason = ?
                WHERE rc.id = ?
                """, request.residentId(), principal.getName(), request.changeType().name(),
                request.startDate(), request.endDate(), request.reason().strip(), id);
        if (updated == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy biến động hoặc hồ sơ cư dân.");
        }
        return Map.of("message", "Đã cập nhật biến động cư trú.");
    }

    private void validateDates(ChangeRequest request) {
        LocalDate start = request.startDate();
        LocalDate end = request.endDate();
        if (start.getYear() < 1000 || start.getYear() > 9999 || (end != null && end.getYear() > 9999)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ngày phải nằm trong khoảng năm 1000–9999.");
        }
        if (end != null && end.isBefore(start)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ngày kết thúc phải từ ngày bắt đầu trở đi.");
        }
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> changeError(ResponseStatusException error) {
        return ResponseEntity.status(error.getStatusCode()).body(Map.of("message", error.getReason()));
    }

    public enum ChangeType { MOVE_IN, MOVE_OUT, TEMPORARY_STAY, TEMPORARY_ABSENCE }

    public record ChangeRequest(@NotNull @Positive Long residentId, @NotNull ChangeType changeType,
                                @NotNull LocalDate startDate, LocalDate endDate,
                                @NotBlank @Size(max = 500) String reason) {}

    public record ResidenceChangeItem(long id, long residentId, String residentName, String currentApartmentCode,
                                      String changeType, LocalDate startDate, LocalDate endDate,
                                      String reason, String approvedByName) {}
}

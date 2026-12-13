package com.BlueMoon.backend.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/vehicles")
public class VehicleController {
    private final JdbcTemplate jdbc;

    public VehicleController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping
    public List<VehicleItem> list() {
        return jdbc.query("""
                SELECT v.id, a.apartment_code, v.license_plate, v.vehicle_type, v.registered_date, v.unregistered_date
                FROM vehicles v JOIN apartments a ON a.id = v.apartment_id
                ORDER BY a.apartment_code, v.license_plate, v.registered_date DESC, v.id
                """, (rs, row) -> new VehicleItem(rs.getLong("id"), rs.getString("apartment_code"),
                rs.getString("license_plate"), rs.getString("vehicle_type"),
                rs.getObject("registered_date", LocalDate.class), rs.getObject("unregistered_date", LocalDate.class)));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional(isolation = Isolation.REPEATABLE_READ)
    public Map<String, String> register(@Valid @RequestBody Registration request) {
        String plate = request.licensePlate().strip().toUpperCase(Locale.ROOT);
        String plateKey = plate.replaceAll("[ .-]", "");
        if (!plateKey.matches("[A-Z0-9]+")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Biển số chỉ gồm chữ, số, dấu chấm hoặc dấu gạch ngang.");
        }
        validateDates(request.registeredDate(), request.unregisteredDate());
        checkOverlap(lockPlate(plateKey), null, request.registeredDate(), request.unregisteredDate());
        int inserted = jdbc.update("""
                INSERT INTO vehicles (apartment_id, license_plate, vehicle_type, registered_date, unregistered_date)
                SELECT id, ?, ?, ?, ? FROM apartments WHERE id = ?
                """, plate, request.vehicleType().name(), request.registeredDate(), request.unregisteredDate(),
                request.apartmentId());
        if (inserted == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy căn hộ.");
        }
        return Map.of("message", "Đã đăng ký xe.");
    }

    @PatchMapping("/{id}/end-date")
    @Transactional(isolation = Isolation.REPEATABLE_READ)
    public Map<String, String> updateEndDate(@PathVariable long id, @RequestBody EndDate request) {
        String plateKey = jdbc.query("SELECT plate_key FROM vehicles WHERE id = ?",
                (rs, row) -> rs.getString(1), id).stream().findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy đăng ký xe."));
        List<RegistrationPeriod> registrations = lockPlate(plateKey);
        RegistrationPeriod current = registrations.stream().filter(item -> item.id() == id).findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy đăng ký xe."));
        LocalDate endDate = request.unregisteredDate();
        validateDates(current.start(), endDate);
        checkOverlap(registrations, id, current.start(), endDate);
        if (endDate != null) {
            LocalDate billedMonth = jdbc.query("""
                    SELECT ci.billing_month, c.start_date
                    FROM charge_items ci JOIN apartment_charges ac ON ac.id = ci.charge_id
                    JOIN fee_campaigns c ON c.id = ac.campaign_id
                    WHERE ci.vehicle_id = ?
                    ORDER BY COALESCE(ci.billing_month, c.start_date) DESC LIMIT 1 FOR UPDATE OF ci
                    """, (rs, row) -> {
                LocalDate month = rs.getObject("billing_month", LocalDate.class);
                return month != null ? month : rs.getObject("start_date", LocalDate.class).withDayOfMonth(1);
            }, id).stream().findFirst().orElse(null);
            if (billedMonth != null && endDate.isBefore(billedMonth)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Ngày cuối gửi xe sớm hơn kỳ đã lập phí.");
            }
        }
        jdbc.update("UPDATE vehicles SET unregistered_date = ? WHERE id = ?", endDate, id);
        return Map.of("message", "Đã cập nhật ngày cuối gửi xe.");
    }

    private List<RegistrationPeriod> lockPlate(String plateKey) {
        return jdbc.query("""
                SELECT id, registered_date, unregistered_date FROM vehicles WHERE plate_key = ? FOR UPDATE
                """, (rs, row) -> new RegistrationPeriod(rs.getLong("id"),
                rs.getObject("registered_date", LocalDate.class), rs.getObject("unregistered_date", LocalDate.class)),
                plateKey);
    }

    private static void checkOverlap(List<RegistrationPeriod> registrations, Long excludeId, LocalDate start,
                                     LocalDate end) {
        boolean overlaps = registrations.stream().filter(item -> excludeId == null || item.id() != excludeId)
                .anyMatch(item -> (end == null || !item.start().isAfter(end))
                        && (item.end() == null || !item.end().isBefore(start)));
        if (overlaps) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Biển số đã được đăng ký trong thời gian này.");
        }
    }

    private static void validateDates(LocalDate start, LocalDate end) {
        if (start.getYear() < 1000 || start.getYear() > 9999 || (end != null && end.getYear() > 9999)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ngày phải nằm trong khoảng năm 1000–9999.");
        }
        if (end != null && end.isBefore(start)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ngày cuối gửi xe phải từ ngày đăng ký trở đi.");
        }
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> vehicleError(ResponseStatusException error) {
        return ResponseEntity.status(error.getStatusCode()).body(Map.of("message", error.getReason()));
    }

    @ExceptionHandler(PessimisticLockingFailureException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public Map<String, String> concurrentChange() {
        return Map.of("message", "Đăng ký xe đang được cập nhật. Hãy làm mới và thử lại.");
    }

    public enum VehicleType { MOTORBIKE, CAR }

    public record Registration(@NotNull @Positive Long apartmentId, @NotBlank @Size(max = 32) String licensePlate,
                               @NotNull VehicleType vehicleType, @NotNull LocalDate registeredDate,
                               LocalDate unregisteredDate) {}
    public record EndDate(LocalDate unregisteredDate) {}
    public record VehicleItem(long id, String apartmentCode, String licensePlate, String vehicleType,
                              LocalDate registeredDate, LocalDate unregisteredDate) {}
    private record RegistrationPeriod(long id, LocalDate start, LocalDate end) {}
}

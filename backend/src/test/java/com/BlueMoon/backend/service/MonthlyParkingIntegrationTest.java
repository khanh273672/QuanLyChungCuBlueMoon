package com.BlueMoon.backend.service;

import com.BlueMoon.backend.controller.VehicleController;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@Transactional
class MonthlyParkingIntegrationTest {
    private static final LocalDate MONTH = LocalDate.of(2001, 5, 1);

    @Autowired JdbcTemplate jdbc;
    @Autowired MonthlyBillingService billing;
    @Autowired VehicleController vehicles;

    private long apartmentId;
    private long feeTypeId;
    private long legacyVehicleId;
    private String legacyPlate;
    private String newPlate;
    private String administrator;

    @BeforeEach
    void createLegacyCharge() {
        String fixture = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        legacyPlate = "OLD-" + fixture;
        newPlate = "NEW-" + fixture;
        administrator = "parking-test-" + fixture;
        long adminId = insert("""
                INSERT INTO users (username, password, full_name, email, phone, role)
                VALUES (?, '!', 'Parking Test', ?, ?, 'ADMIN')
                """, administrator, administrator + "@example.test", "test-" + fixture);
        apartmentId = insert("""
                INSERT INTO apartments (apartment_code, floor, area, status)
                VALUES (?, 1, 50, 'OCCUPIED')
                """, "PARK-" + fixture);
        feeTypeId = insert("""
                INSERT INTO fee_types (name, category, unit_price, is_mandatory, description)
                VALUES ('Parking test', 'CAR_PARKING', 70000, TRUE, '')
                """);
        legacyVehicleId = registerVehicle(legacyPlate);
        long campaignId = insert("""
                INSERT INTO fee_campaigns (fee_type_id, created_by, name, start_date, status)
                VALUES (?, ?, 'Legacy parking', ?, 'OPEN')
                """, feeTypeId, adminId, MONTH.plusDays(9));
        long chargeId = insert("""
                INSERT INTO apartment_charges (campaign_id, apartment_id, amount_due)
                VALUES (?, ?, 70000)
                """, campaignId, apartmentId);
        jdbc.update("INSERT INTO charge_items (charge_id, vehicle_id, amount) VALUES (?, ?, 70000)",
                chargeId, legacyVehicleId);
    }

    @Test
    void billsOnlyVehiclesStillMissingAChargeInAPartiallyBilledMonth() {
        long newVehicleId = registerVehicle(newPlate);

        var preview = billing.preview(request(null));

        assertThat(preview.rows()).extracting(MonthlyBillingService.PreviewLine::reference)
                .contains(newPlate).doesNotContain(legacyPlate);

        billing.create(request(preview.revision()), administrator);

        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM charge_items WHERE vehicle_id = ?",
                Integer.class, legacyVehicleId)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT billing_month FROM charge_items WHERE vehicle_id = ?",
                LocalDate.class, newVehicleId)).isEqualTo(MONTH);
        assertThat(assertThrows(ResponseStatusException.class, () -> billing.preview(request(null))).getStatusCode())
                .isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void protectsTheMonthOfALegacyChargeWhenEndingARegistration() {
        vehicles.updateEndDate(legacyVehicleId, new VehicleController.EndDate(MONTH));

        var error = assertThrows(ResponseStatusException.class,
                () -> vehicles.updateEndDate(legacyVehicleId, new VehicleController.EndDate(MONTH.minusDays(1))));

        assertThat(error.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(jdbc.queryForObject("SELECT unregistered_date FROM vehicles WHERE id = ?",
                LocalDate.class, legacyVehicleId)).isEqualTo(MONTH);
    }

    private MonthlyBillingService.BillingRequest request(String revision) {
        return new MonthlyBillingService.BillingRequest(feeTypeId, "Parking test", "2001-05",
                null, null, null, null, revision);
    }

    private long registerVehicle(String plate) {
        return insert("""
                INSERT INTO vehicles (apartment_id, license_plate, vehicle_type, registered_date)
                VALUES (?, ?, 'CAR', ?)
                """, apartmentId, plate, MONTH.minusMonths(1));
    }

    private long insert(String sql, Object... arguments) {
        jdbc.update(sql, arguments);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }
}

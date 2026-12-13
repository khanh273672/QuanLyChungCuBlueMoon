package com.BlueMoon.backend.service;

import com.BlueMoon.backend.dto.CampaignResponse;
import com.BlueMoon.backend.model.Apartment;
import com.BlueMoon.backend.model.ApartmentCharge;
import com.BlueMoon.backend.model.FeeCategory;
import com.BlueMoon.backend.model.FeeType;
import com.BlueMoon.backend.repository.ApartmentChargeRepository;
import com.BlueMoon.backend.repository.ApartmentRepository;
import com.BlueMoon.backend.repository.FeeTypeRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class MonthlyBillingService {
    private final JdbcTemplate jdbc;
    private final FeeTypeRepository types;
    private final ApartmentRepository apartments;
    private final ApartmentChargeRepository charges;
    private final FeeCampaignService campaigns;

    public MonthlyBillingService(JdbcTemplate jdbc, FeeTypeRepository types, ApartmentRepository apartments,
                                 ApartmentChargeRepository charges, FeeCampaignService campaigns) {
        this.jdbc = jdbc;
        this.types = types;
        this.apartments = apartments;
        this.charges = charges;
        this.campaigns = campaigns;
    }

    @Transactional(readOnly = true)
    public Preview preview(BillingRequest request) {
        Plan plan = plan(request, feeType(request.feeTypeId(), false), false);
        return new Preview(plan.entries().stream().map(entry -> new PreviewLine(entry.apartmentCode(),
                entry.reference(), entry.amount().toPlainString())).toList(), plan.totals().size(),
                plan.totals().values().stream().reduce(BigDecimal.ZERO, BigDecimal::add).toPlainString(), revision(plan));
    }

    @Transactional
    public CampaignResponse create(BillingRequest request, String username) {
        FeeType type = feeType(request.feeTypeId(), true);
        Plan plan = plan(request, type, true);
        if (!revision(plan).equals(request.previewRevision())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Chi tiết khoản thu đã thay đổi. Hãy xem trước lại.");
        }
        var campaign = campaigns.openCampaign(type, username, request.name(), plan.month().atDay(1),
                plan.month().atEndOfMonth());

        Map<Long, Long> chargeIds = new LinkedHashMap<>();
        plan.totals().forEach((apartmentId, due) -> {
            var charge = new ApartmentCharge();
            charge.setCampaign(campaign);
            charge.setApartment(apartments.getReferenceById(apartmentId));
            charge.setDueDate(request.dueDate());
            charge.setAmountDue(due);
            chargeIds.put(apartmentId, charges.save(charge).getId());
        });

        try {
            jdbc.batchUpdate("""
                    INSERT INTO charge_items (charge_id, rate_id, vehicle_id, quantity, applied_unit_price,
                                              amount, provider_name, provider_ref, billing_month, billing_category)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """, plan.entries(), plan.entries().size(), (ps, entry) -> {
                ps.setLong(1, chargeIds.get(entry.apartmentId()));
                ps.setObject(2, entry.rateId());
                ps.setObject(3, entry.vehicleId());
                ps.setObject(4, entry.vehicleId() == null ? null : 1);
                ps.setBigDecimal(5, entry.unitPrice());
                ps.setBigDecimal(6, entry.amount());
                ps.setString(7, plan.provider());
                ps.setString(8, entry.vehicleId() == null ? entry.reference() : null);
                ps.setObject(9, plan.month().atDay(1));
                ps.setString(10, type.getCategory().name());
            });
        } catch (DuplicateKeyException error) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Xe hoặc hóa đơn đã được lập phí trong kỳ này.", error);
        }
        return CampaignResponse.from(campaign, chargeIds.size());
    }

    public List<BillingItem> items(long campaignId) {
        return jdbc.query("""
                SELECT ci.id, a.apartment_code, ci.billing_month, v.license_plate, ci.provider_name,
                       ci.provider_ref, ci.amount
                FROM charge_items ci JOIN apartment_charges ac ON ac.id = ci.charge_id
                JOIN apartments a ON a.id = ac.apartment_id LEFT JOIN vehicles v ON v.id = ci.vehicle_id
                WHERE ac.campaign_id = ? AND ci.billing_month IS NOT NULL
                ORDER BY a.apartment_code, ci.id
                """, (rs, row) -> new BillingItem(rs.getLong("id"), rs.getString("apartment_code"),
                rs.getObject("billing_month", LocalDate.class).toString().substring(0, 7),
                rs.getString("license_plate"), rs.getString("provider_name"), rs.getString("provider_ref"),
                rs.getBigDecimal("amount").toPlainString()), campaignId);
    }

    private FeeType feeType(long id, boolean locking) {
        return (locking ? types.findByIdForUpdate(id) : types.findById(id))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy loại phí."));
    }

    private Plan plan(BillingRequest request, FeeType type, boolean locking) {
        YearMonth month = YearMonth.parse(request.month());
        if (request.dueDate() != null
                && (request.dueDate().isBefore(month.atDay(1)) || request.dueDate().getYear() > 9999)) {
            throw invalid("Hạn đóng phải từ ngày đầu kỳ trở đi.");
        }
        String provider = request.providerName() == null ? null : request.providerName().strip();
        List<Entry> entries = switch (type.getCategory()) {
            case MOTORBIKE_PARKING, CAR_PARKING -> {
                if (provider != null || request.invoices() != null) {
                    throw invalid("Đợt phí gửi xe sử dụng danh sách xe đăng ký.");
                }
                yield parkingEntries(request, type, month, locking);
            }
            case ELECTRICITY, WATER, INTERNET -> {
                if (provider == null || provider.isEmpty() || request.invoices() == null || request.invoices().isEmpty()
                        || request.unitPrice() != null) {
                    throw invalid("Cần nhập nhà cung cấp và ít nhất một hóa đơn thu hộ.");
                }
                yield invoiceEntries(request.invoices(), type, provider, month);
            }
            default -> throw invalid("Loại phí này không dùng để lập phí theo tháng.");
        };
        Map<Long, BigDecimal> totals = new LinkedHashMap<>();
        entries.forEach(entry -> totals.merge(entry.apartmentId(), entry.amount(), BigDecimal::add));
        if (totals.values().stream().anyMatch(total -> total.precision() > 18)) {
            throw invalid("Tổng phải thu của một căn vượt giới hạn 18 chữ số.");
        }
        return new Plan(month, provider, entries, totals);
    }

    private List<Entry> parkingEntries(BillingRequest request, FeeType type, YearMonth month, boolean locking) {
        LocalDate cutoff = month.atDay(1);
        Rate rate = request.unitPrice() != null ? new Rate(null, request.unitPrice()) : jdbc.query("""
                SELECT id, unit_price FROM fee_rates WHERE fee_type_id = ? AND unit = 'xe/tháng'
                  AND valid_from <= ? AND (valid_to IS NULL OR valid_to >= ?)
                ORDER BY valid_from DESC LIMIT 1
                """, (rs, row) -> new Rate(rs.getLong("id"), rs.getBigDecimal("unit_price")), type.getId(), cutoff,
                cutoff).stream().findFirst().orElse(new Rate(null, type.getUnitPrice()));
        if (rate.amount() == null || rate.amount().signum() <= 0 || rate.amount().stripTrailingZeros().scale() > 0) {
            throw invalid("Đơn giá mỗi xe phải là số nguyên dương tính theo đồng.");
        }
        BigDecimal amount = rate.amount().setScale(0);
        String sql = """
                SELECT v.id, v.apartment_id, v.license_plate, a.apartment_code,
                       EXISTS (
                           SELECT 1 FROM charge_items ci JOIN apartment_charges ac ON ac.id = ci.charge_id
                           JOIN fee_campaigns c ON c.id = ac.campaign_id
                           WHERE ci.vehicle_id = v.id AND (ci.billing_month = ?
                             OR (ci.billing_month IS NULL AND c.start_date BETWEEN ? AND ?))
                       ) AS billed
                FROM vehicles v JOIN apartments a ON a.id = v.apartment_id
                WHERE v.vehicle_type = ? AND v.registered_date <= ?
                  AND (v.unregistered_date IS NULL OR v.unregistered_date >= ?)
                ORDER BY a.apartment_code, v.license_plate, v.id
                """;
        if (locking) sql += " FOR UPDATE OF v";
        String vehicleType = type.getCategory() == FeeCategory.CAR_PARKING ? "CAR" : "MOTORBIKE";
        List<Entry> entries = jdbc.query(sql, rs -> {
            if (!rs.next()) throw invalid("Không có xe thuộc loại này đang gửi vào ngày đầu kỳ.");
            List<Entry> unbilled = new ArrayList<>();
            do {
                if (!rs.getBoolean("billed")) {
                    unbilled.add(new Entry(rs.getLong("apartment_id"), rs.getString("apartment_code"), rs.getLong("id"),
                            rate.id(), rs.getString("license_plate"), amount, amount));
                }
            } while (rs.next());
            return unbilled;
        }, cutoff, cutoff, month.atEndOfMonth(), vehicleType, cutoff, cutoff);
        if (entries.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Tất cả xe đủ điều kiện đã được lập phí trong kỳ này.");
        }
        return entries;
    }

    private List<Entry> invoiceEntries(List<Invoice> invoices, FeeType type, String provider, YearMonth month) {
        var ids = invoices.stream().map(Invoice::apartmentId).distinct().toList();
        var byId = apartments.findAllById(ids).stream().collect(Collectors.toMap(Apartment::getId, Function.identity()));
        if (byId.size() != ids.size()) throw invalid("Có căn hộ không tồn tại trong danh sách hóa đơn.");
        var seen = new HashSet<String>();
        return invoices.stream().map(invoice -> {
            String reference = invoice.reference().strip();
            if (!seen.add(reference.toUpperCase(Locale.ROOT)) || Boolean.TRUE.equals(jdbc.queryForObject("""
                    SELECT EXISTS (
                        SELECT 1 FROM charge_items ci JOIN apartment_charges ac ON ac.id = ci.charge_id
                        JOIN fee_campaigns c ON c.id = ac.campaign_id JOIN fee_types ft ON ft.id = c.fee_type_id
                        WHERE ci.provider_name = ? AND ci.provider_ref = ? AND ft.category = ?
                          AND (ci.billing_month = ? OR (ci.billing_month IS NULL AND c.start_date BETWEEN ? AND ?))
                    )
                    """, Boolean.class, provider, reference, type.getCategory().name(), month.atDay(1),
                    month.atDay(1), month.atEndOfMonth()))) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Hóa đơn " + reference + " đã được nhập trong kỳ này.");
            }
            Apartment apartment = byId.get(invoice.apartmentId());
            return new Entry(apartment.getId(), apartment.getApartmentCode(), null, null, reference, null,
                    invoice.amount().setScale(0));
        }).toList();
    }

    private static ResponseStatusException invalid(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    private static String revision(Plan plan) {
        return UUID.nameUUIDFromBytes(plan.toString().getBytes(StandardCharsets.UTF_8)).toString();
    }

    public record BillingRequest(@NotNull @Positive Long feeTypeId, @NotBlank @Size(max = 180) String name,
                                 @NotNull @Pattern(regexp = "[1-9][0-9]{3}-(0[1-9]|1[0-2])") String month,
                                 LocalDate dueDate, @Positive @Digits(integer = 14, fraction = 0) BigDecimal unitPrice,
                                 @Size(max = 160) String providerName,
                                 @Size(max = 500) List<@NotNull @Valid Invoice> invoices,
                                 @Size(max = 36) String previewRevision) {}
    public record Invoice(@NotNull @Positive Long apartmentId, @NotBlank @Size(max = 120) String reference,
                          @NotNull @Positive @Digits(integer = 18, fraction = 0) BigDecimal amount) {}
    public record Preview(List<PreviewLine> rows, int apartmentCount, String totalDue, String revision) {}
    public record PreviewLine(String apartmentCode, String reference, String amount) {}
    public record BillingItem(long id, String apartmentCode, String month, String plate, String providerName,
                              String providerRef, String amount) {}
    private record Rate(Long id, BigDecimal amount) {}
    private record Entry(long apartmentId, String apartmentCode, Long vehicleId, Long rateId, String reference,
                         BigDecimal unitPrice, BigDecimal amount) {}
    private record Plan(YearMonth month, String provider, List<Entry> entries, Map<Long, BigDecimal> totals) {}
}

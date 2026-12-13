package com.BlueMoon.backend.service;

import com.BlueMoon.backend.model.CampaignStatus;
import com.BlueMoon.backend.model.Payment;
import com.BlueMoon.backend.repository.ApartmentChargeRepository;
import com.BlueMoon.backend.repository.FeeCampaignRepository;
import com.BlueMoon.backend.repository.PaymentRepository;
import com.BlueMoon.backend.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class ResidentFeeService {
    public record Charge(long id, String campaign, String status, LocalDate dueDate, String due,
                         String received, String pending, String outstanding, String available,
                         List<ChargeLine> billingItems) {}
    public record ChargeLine(long id, long chargeId, String month, String plate, String providerName,
                             String providerRef, String amount) {}
    public record Receipt(String receiptNo, String campaign, String amount, String status) {}
    public record Dashboard(String username, String apartmentCode, List<Charge> charges, List<Receipt> receipts) {}

    private record Account(long id, Long apartmentId, String apartmentCode) {}
    private record Balance(long chargeId, String name, String status, LocalDate dueDate,
                           BigDecimal due, BigDecimal received, BigDecimal pending) {
        BigDecimal outstanding() { return due.subtract(received).max(BigDecimal.ZERO); }
        BigDecimal available() { return outstanding().subtract(pending).max(BigDecimal.ZERO); }
    }

    private static final String BALANCES = """
            SELECT ac.id, c.name, c.status, ac.due_date, COALESCE(ac.amount_due, 0) AS amount_due,
                   COALESCE(SUM(CASE WHEN p.status = 'CONFIRMED' THEN p.amount ELSE 0 END), 0) AS received,
                   COALESCE(SUM(CASE WHEN p.status = 'PENDING' THEN p.amount ELSE 0 END), 0) AS pending
            FROM apartment_charges ac
            JOIN fee_campaigns c ON c.id = ac.campaign_id
            JOIN fee_types ft ON ft.id = c.fee_type_id
            LEFT JOIN payments p ON p.charge_id = ac.id AND p.status IN ('PENDING', 'CONFIRMED')
            WHERE ac.apartment_id = ? AND ft.is_mandatory = TRUE AND c.status <> 'DRAFT'
            """;
    private static final String BALANCE_GROUP = """
            GROUP BY ac.id, c.id, c.name, c.status, ac.due_date, ac.amount_due
            """;

    private final JdbcTemplate jdbc;
    private final FeeCampaignRepository campaigns;
    private final ApartmentChargeRepository charges;
    private final PaymentRepository payments;
    private final UserRepository users;
    private final PaymentService paymentService;

    public ResidentFeeService(JdbcTemplate jdbc, FeeCampaignRepository campaigns, ApartmentChargeRepository charges,
                              PaymentRepository payments, UserRepository users, PaymentService paymentService) {
        this.jdbc = jdbc;
        this.campaigns = campaigns;
        this.charges = charges;
        this.payments = payments;
        this.users = users;
        this.paymentService = paymentService;
    }

    @Transactional(readOnly = true)
    public Dashboard dashboard(String username) {
        Account account = account(username, false);
        if (account.apartmentId() == null) {
            return new Dashboard(username, null, List.of(), List.of());
        }
        Map<Long, List<ChargeLine>> billingItems = jdbc.query("""
                SELECT ci.id, ci.charge_id, ci.billing_month, v.license_plate, ci.provider_name, ci.provider_ref, ci.amount
                FROM charge_items ci JOIN apartment_charges ac ON ac.id = ci.charge_id
                LEFT JOIN vehicles v ON v.id = ci.vehicle_id
                WHERE ac.apartment_id = ? AND ci.billing_month IS NOT NULL ORDER BY ci.id
                """, (rs, row) -> new ChargeLine(rs.getLong("id"), rs.getLong("charge_id"),
                rs.getObject("billing_month", LocalDate.class).toString().substring(0, 7),
                rs.getString("license_plate"), rs.getString("provider_name"), rs.getString("provider_ref"),
                rs.getBigDecimal("amount").toPlainString()), account.apartmentId()).stream()
                .collect(Collectors.groupingBy(ChargeLine::chargeId));
        var items = jdbc.query(BALANCES + BALANCE_GROUP + " ORDER BY c.id DESC", (rs, row) -> balance(rs),
                account.apartmentId()).stream().map(b -> new Charge(b.chargeId(), b.name(), b.status(), b.dueDate(),
                b.due().toPlainString(), b.received().toPlainString(), b.pending().toPlainString(),
                b.outstanding().toPlainString(), b.available().toPlainString(),
                billingItems.getOrDefault(b.chargeId(), List.of()))).toList();
        var receipts = jdbc.query("""
                SELECT p.receipt_no, c.name, p.amount, p.status
                FROM payments p
                JOIN apartment_charges ac ON ac.id = p.charge_id
                JOIN fee_campaigns c ON c.id = ac.campaign_id
                WHERE p.recorded_by = ? AND ac.apartment_id = ?
                ORDER BY p.id DESC
                """, (rs, row) -> new Receipt(rs.getString("receipt_no"), rs.getString("name"),
                rs.getBigDecimal("amount").toPlainString(), rs.getString("status")), account.id(), account.apartmentId());
        return new Dashboard(username, account.apartmentCode(), items, receipts);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Receipt submit(String username, long chargeId, BigDecimal amount, String transactionRef) {
        Account account = account(username, true);
        if (account.apartmentId() == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Tài khoản chưa được liên kết với căn hộ");
        }
        String reference = transactionRef.trim();
        long campaignId = ownedCampaign(account, chargeId);
        // Keep the same lock as the admin while recording and reserving the balance.
        var campaign = campaigns.findByIdForUpdate(campaignId).orElseThrow(ResidentFeeService::notFound);
        var previous = payments.findByTransactionRef(reference);
        if (previous.isPresent()) {
            Payment payment = previous.get();
            if (payment.getCharge().getId().equals(chargeId) && payment.getRecordedBy().getId().equals(account.id())
                    && payment.getAmount().compareTo(amount) == 0) {
                return receipt(payment, campaign.getName());
            }
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Mã giao dịch đã được sử dụng");
        }
        if (campaign.getStatus() != CampaignStatus.OPEN) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Đợt thu này đã ngừng nhận khoản nộp mới");
        }
        Payment saved = paymentService.savePendingPayment(charges.getReferenceById(chargeId),
                users.getReferenceById(account.id()), "RES-" + UUID.randomUUID(), amount, "TRANSFER", reference);
        return receipt(saved, campaign.getName());
    }

    private Account account(String username, boolean lock) {
        String sql = """
                SELECT u.id, r.apartment_id, a.apartment_code
                FROM users u
                LEFT JOIN residents r ON r.id = u.resident_id
                LEFT JOIN apartments a ON a.id = r.apartment_id
                WHERE u.username = ? AND u.role = 'RESIDENT' AND u.status = 'ACTIVE'
                """;
        // Hold the account and its resident profile steady while recording a payment.
        if (lock) {
            sql += " FOR UPDATE OF u, r";
        }
        return jdbc.query(sql, (rs, row) -> new Account(rs.getLong("id"), rs.getObject("apartment_id", Long.class),
                rs.getString("apartment_code")), username).stream().findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Tài khoản cư dân chưa hoạt động"));
    }

    private long ownedCampaign(Account account, long chargeId) {
        return jdbc.query("""
                SELECT c.id
                FROM apartment_charges ac
                JOIN fee_campaigns c ON c.id = ac.campaign_id
                JOIN fee_types ft ON ft.id = c.fee_type_id
                WHERE ac.apartment_id = ? AND ac.id = ? AND ft.is_mandatory = TRUE AND c.status <> 'DRAFT'
                """, (rs, row) -> rs.getLong("id"), account.apartmentId(), chargeId)
                .stream().findFirst().orElseThrow(ResidentFeeService::notFound);
    }

    private static Balance balance(java.sql.ResultSet rs) throws java.sql.SQLException {
        return new Balance(rs.getLong("id"), rs.getString("name"),
                rs.getString("status"), rs.getObject("due_date", LocalDate.class), rs.getBigDecimal("amount_due"),
                rs.getBigDecimal("received"), rs.getBigDecimal("pending"));
    }

    private static Receipt receipt(Payment payment, String campaign) {
        return new Receipt(payment.getReceiptNo(), campaign, payment.getAmount().toPlainString(), payment.getStatus());
    }

    private static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy khoản phí của căn hộ");
    }
}

package com.BlueMoon.backend.service;

import com.fasterxml.jackson.annotation.JsonFormat;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class ContributionReportService {
    public record Campaign(long id, String name, LocalDate startDate, LocalDate endDate) {}

    public record ApartmentTotal(String apartmentCode, long paymentCount,
                                 @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal amount,
                                 LocalDateTime lastPaidAt) {}

    public record Report(@JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal totalReceived,
                         int apartmentCount, long paymentCount, List<ApartmentTotal> apartments) {}

    private final JdbcTemplate jdbc;

    public ContributionReportService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Campaign> campaigns() {
        return jdbc.query("""
                SELECT c.id, c.name, c.start_date, c.end_date
                FROM fee_campaigns c
                JOIN fee_types ft ON ft.id = c.fee_type_id
                WHERE ft.category = 'CONTRIBUTION' AND ft.is_mandatory = FALSE
                ORDER BY CASE c.status WHEN 'OPEN' THEN 0 WHEN 'CLOSED' THEN 1 ELSE 2 END,
                         c.start_date DESC, c.id DESC
                """, (rs, index) -> new Campaign(rs.getLong("id"), rs.getString("name"),
                rs.getObject("start_date", LocalDate.class), rs.getObject("end_date", LocalDate.class)));
    }

    public Optional<Report> report(long campaignId, LocalDate from, LocalDate to) {
        // MySQL DATETIME cannot represent the day after 9999-12-31.
        LocalDate until = to == null || to.equals(LocalDate.of(9999, 12, 31)) ? null : to.plusDays(1);
        // Keep the campaign row even when there are no qualifying payments.
        // Derive the summary and detail from a single snapshot, grouped by apartment ID.
        var rows = jdbc.query("""
                SELECT a.apartment_code, COUNT(p.id) AS payment_count,
                       SUM(p.amount) AS amount, MAX(p.paid_at) AS last_paid_at
                FROM fee_campaigns c
                JOIN fee_types ft ON ft.id = c.fee_type_id
                LEFT JOIN apartment_charges ac ON ac.campaign_id = c.id
                LEFT JOIN apartments a ON a.id = ac.apartment_id
                LEFT JOIN payments p ON p.charge_id = ac.id AND p.status = 'CONFIRMED'
                    AND (? IS NULL OR p.paid_at >= ?)
                    AND (? IS NULL OR p.paid_at < ?)
                WHERE c.id = ? AND ft.category = 'CONTRIBUTION' AND ft.is_mandatory = FALSE
                GROUP BY a.id, a.apartment_code
                ORDER BY amount DESC, a.apartment_code
                """, (rs, index) -> new ApartmentTotal(rs.getString("apartment_code"),
                rs.getLong("payment_count"), rs.getBigDecimal("amount"),
                rs.getObject("last_paid_at", LocalDateTime.class)),
                from, from, until, until, campaignId);

        if (rows.isEmpty()) {
            return Optional.empty();
        }
        var apartments = rows.stream().filter(row -> row.paymentCount() > 0).toList();
        var total = apartments.stream().map(ApartmentTotal::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
        long payments = apartments.stream().mapToLong(ApartmentTotal::paymentCount).sum();
        return Optional.of(new Report(total, apartments.size(), payments, apartments));
    }
}

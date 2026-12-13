package com.BlueMoon.backend.service;

import com.fasterxml.jackson.annotation.JsonFormat;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
public class MandatoryFeeReportService {
    public record Campaign(long id, String name, String feeTypeName, String status,
                           LocalDate startDate, LocalDate endDate) {}

    public record ApartmentBalance(String apartmentCode,
                                   @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal due,
                                   @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal received,
                                   @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal outstanding) {}

    public record Report(@JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal totalDue,
                         @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal totalReceived,
                         @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal totalOutstanding,
                         List<ApartmentBalance> apartments) {}

    private final JdbcTemplate jdbc;

    public MandatoryFeeReportService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Campaign> campaigns() {
        return jdbc.query("""
                SELECT c.id, c.name, ft.name AS fee_type_name, c.status, c.start_date, c.end_date
                FROM fee_campaigns c
                JOIN fee_types ft ON ft.id = c.fee_type_id
                WHERE ft.is_mandatory = TRUE
                ORDER BY CASE c.status WHEN 'OPEN' THEN 0 WHEN 'CLOSED' THEN 1 ELSE 2 END,
                         c.start_date DESC, c.id DESC
                """, (rs, index) -> new Campaign(rs.getLong("id"), rs.getString("name"),
                rs.getString("fee_type_name"), rs.getString("status"),
                rs.getObject("start_date", LocalDate.class), rs.getObject("end_date", LocalDate.class)));
    }

    public Optional<Report> report(long campaignId) {
        // One result per charge keeps the amount due independent of the number of receipts.
        var rows = jdbc.query("""
                SELECT a.apartment_code, COALESCE(ac.amount_due, 0) AS due,
                       COALESCE(SUM(p.amount), 0) AS received
                FROM fee_campaigns c
                JOIN fee_types ft ON ft.id = c.fee_type_id
                LEFT JOIN apartment_charges ac ON ac.campaign_id = c.id
                LEFT JOIN apartments a ON a.id = ac.apartment_id
                LEFT JOIN payments p ON p.charge_id = ac.id AND p.status = 'CONFIRMED'
                WHERE c.id = ? AND ft.is_mandatory = TRUE
                GROUP BY ac.id, ac.amount_due, a.apartment_code
                ORDER BY a.apartment_code
                """, (rs, index) -> {
            BigDecimal due = rs.getBigDecimal("due");
            BigDecimal received = rs.getBigDecimal("received");
            // An overpayment belongs to that apartment and cannot offset another apartment's balance.
            return new ApartmentBalance(rs.getString("apartment_code"), due, received,
                    due.subtract(received).max(BigDecimal.ZERO));
        }, campaignId);

        if (rows.isEmpty()) {
            return Optional.empty();
        }
        var apartments = rows.stream().filter(row -> row.apartmentCode() != null).toList();
        BigDecimal totalDue = BigDecimal.ZERO;
        BigDecimal totalReceived = BigDecimal.ZERO;
        BigDecimal totalOutstanding = BigDecimal.ZERO;
        for (ApartmentBalance apartment : apartments) {
            totalDue = totalDue.add(apartment.due());
            totalReceived = totalReceived.add(apartment.received());
            totalOutstanding = totalOutstanding.add(apartment.outstanding());
        }
        return Optional.of(new Report(totalDue, totalReceived, totalOutstanding, apartments));
    }
}

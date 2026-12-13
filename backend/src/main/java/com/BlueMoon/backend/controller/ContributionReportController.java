package com.BlueMoon.backend.controller;

import com.BlueMoon.backend.service.ContributionReportService;
import com.BlueMoon.backend.service.ContributionReportService.Campaign;
import com.BlueMoon.backend.service.ContributionReportService.Report;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/admin/contribution-reports")
public class ContributionReportController {
    private static final Logger log = LoggerFactory.getLogger(ContributionReportController.class);
    private final ContributionReportService service;

    public ContributionReportController(ContributionReportService service) {
        this.service = service;
    }

    @GetMapping("/campaigns")
    public List<Campaign> campaigns() {
        return service.campaigns();
    }

    @GetMapping("/{campaignId}")
    public ResponseEntity<Report> report(@PathVariable long campaignId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        if ((from != null && to != null && from.isAfter(to))
                || (from != null && (from.getYear() < 1000 || from.getYear() > 9999))
                || (to != null && (to.getYear() < 1000 || to.getYear() > 9999))) {
            return ResponseEntity.badRequest().build();
        }
        return ResponseEntity.of(service.report(campaignId, from, to));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Void> invalidFilter() {
        return ResponseEntity.badRequest().build();
    }

    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<Void> unavailable(DataAccessException error) {
        log.error("Cannot read contribution report", error);
        return ResponseEntity.status(503).build();
    }
}

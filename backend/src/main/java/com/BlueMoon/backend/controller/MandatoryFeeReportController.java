package com.BlueMoon.backend.controller;

import com.BlueMoon.backend.service.MandatoryFeeReportService;
import com.BlueMoon.backend.service.MandatoryFeeReportService.Campaign;
import com.BlueMoon.backend.service.MandatoryFeeReportService.Report;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/mandatory-fee-reports")
public class MandatoryFeeReportController {
    private final MandatoryFeeReportService service;

    public MandatoryFeeReportController(MandatoryFeeReportService service) {
        this.service = service;
    }

    @GetMapping("/campaigns")
    public List<Campaign> campaigns() {
        return service.campaigns();
    }

    @GetMapping("/{campaignId}")
    public ResponseEntity<Report> report(@PathVariable long campaignId) {
        return ResponseEntity.of(service.report(campaignId));
    }
}

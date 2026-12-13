package com.BlueMoon.backend.controller;

import com.BlueMoon.backend.dto.CampaignResponse;
import com.BlueMoon.backend.service.MonthlyBillingService;
import jakarta.validation.Valid;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/billing")
public class MonthlyBillingController {
    private final MonthlyBillingService billing;

    public MonthlyBillingController(MonthlyBillingService billing) {
        this.billing = billing;
    }

    @PostMapping("/preview")
    public MonthlyBillingService.Preview preview(@Valid @RequestBody MonthlyBillingService.BillingRequest request) {
        return billing.preview(request);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CampaignResponse create(@Valid @RequestBody MonthlyBillingService.BillingRequest request, Principal principal) {
        return billing.create(request, principal.getName());
    }

    @GetMapping("/{campaignId}/items")
    public List<MonthlyBillingService.BillingItem> items(@PathVariable long campaignId) {
        return billing.items(campaignId);
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> billingError(ResponseStatusException error) {
        return ResponseEntity.status(error.getStatusCode()).body(Map.of("message", error.getReason()));
    }

    @ExceptionHandler(PessimisticLockingFailureException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public Map<String, String> concurrentBilling() {
        return Map.of("message", "Phí hoặc đăng ký xe đang được cập nhật. Hãy xem trước lại.");
    }
}

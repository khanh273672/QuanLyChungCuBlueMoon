package com.BlueMoon.backend.controller;

import com.BlueMoon.backend.dto.CreatePaymentRequest;
import com.BlueMoon.backend.dto.PaymentListItem;
import com.BlueMoon.backend.dto.PaymentResponse;
import com.BlueMoon.backend.service.PaymentService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @GetMapping
    public List<PaymentListItem> list(@RequestParam Long campaignId) {
        return paymentService.findForCampaign(campaignId);
    }

    @PostMapping
    public ResponseEntity<?> recordPayment(@RequestBody CreatePaymentRequest request, Principal principal) {
        try {
            PaymentResponse response = paymentService.recordPayment(request, principal.getName());
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (DataIntegrityViolationException ex) {
            // A concurrent request for another campaign can win the unique receipt constraint.
            // Check the persisted receipt after the insert transaction has rolled back.
            PaymentResponse response = paymentService.findRecordedPayment(request).orElseThrow(() -> ex);
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        }
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> paymentStatusError(ResponseStatusException ex) {
        return ResponseEntity.status(ex.getStatusCode()).body(Map.of("message", ex.getReason()));
    }

    @PatchMapping("/{id}/confirm")
    public ResponseEntity<?> confirmPayment(@PathVariable Long id) {
        try {
            PaymentResponse response = paymentService.confirmPayment(id);
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        }
    }

    @PatchMapping("/{id}/reject")
    public PaymentResponse rejectPayment(@PathVariable Long id) {
        return paymentService.rejectResidentPayment(id);
    }

    @PatchMapping("/{id}/void")
    public PaymentResponse voidPayment(@PathVariable Long id) {
        return paymentService.voidAdminPayment(id);
    }
}

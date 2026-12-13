package com.BlueMoon.backend.controller;

import com.BlueMoon.backend.service.ResidentFeeService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.security.Principal;
import java.util.Map;

@RestController
@RequestMapping("/api/resident/fees")
public class ResidentFeeController {
    private final ResidentFeeService service;

    public ResidentFeeController(ResidentFeeService service) {
        this.service = service;
    }

    @GetMapping
    public ResidentFeeService.Dashboard dashboard(Principal principal) {
        return service.dashboard(principal.getName());
    }

    @PostMapping("/{chargeId}/payments")
    @ResponseStatus(HttpStatus.CREATED)
    public ResidentFeeService.Receipt submit(@PathVariable long chargeId, @Valid @RequestBody Submission request,
                                             Principal principal) {
        try {
            return service.submit(principal.getName(), chargeId, request.amount(), request.transactionRef());
        } catch (DataIntegrityViolationException error) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Không thể lưu khoản nộp trùng mã giao dịch");
        }
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> feeError(ResponseStatusException error) {
        return ResponseEntity.status(error.getStatusCode()).body(Map.of("message", error.getReason()));
    }

    public record Submission(@NotNull @Positive @Digits(integer = 18, fraction = 0) BigDecimal amount,
                             @NotBlank @Size(max = 120) String transactionRef) {}
}

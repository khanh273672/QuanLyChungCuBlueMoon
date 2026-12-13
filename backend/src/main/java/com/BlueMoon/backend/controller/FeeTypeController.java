package com.BlueMoon.backend.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import com.BlueMoon.backend.dto.FeeTypeRequest;
import com.BlueMoon.backend.dto.FeeTypeResponse;
import com.BlueMoon.backend.service.FeeTypeService;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/fee-types")
public class FeeTypeController {
    private final FeeTypeService service;

    public FeeTypeController(FeeTypeService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FeeTypeResponse create(@Valid @RequestBody FeeTypeRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    public FeeTypeResponse update(@PathVariable Long id, @Valid @RequestBody FeeTypeRequest request) {
        return service.update(id, request);
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> feeTypeError(ResponseStatusException error) {
        return ResponseEntity.status(error.getStatusCode()).body(Map.of("message", error.getReason()));
    }

    @GetMapping
    public List<FeeTypeResponse> list() {
        return service.findAll();
    }
}

package com.BlueMoon.backend.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import com.BlueMoon.backend.dto.FeeTypeRequest;
import com.BlueMoon.backend.dto.FeeTypeResponse;
import com.BlueMoon.backend.service.FeeTypeService;
import java.util.List;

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

    @GetMapping
    public List<FeeTypeResponse> list() {
        return service.findAll();
    }
}

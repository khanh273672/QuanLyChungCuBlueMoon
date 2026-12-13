package vn.bluemoon.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import vn.bluemoon.dto.FeeTypeRequest;
import vn.bluemoon.dto.FeeTypeResponse;
import vn.bluemoon.service.FeeTypeService;
import java.util.List;

@RestController
@RequestMapping("/api/fee-types")
@RequiredArgsConstructor
public class FeeTypeController {
    private final FeeTypeService service;

    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public FeeTypeResponse create(@Valid @RequestBody FeeTypeRequest r) { return service.create(r); }

    @GetMapping
    public List<FeeTypeResponse> list() { return service.findAll(); }
}

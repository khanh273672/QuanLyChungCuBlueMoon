package com.BlueMoon.backend.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import com.BlueMoon.backend.dto.*;
import com.BlueMoon.backend.service.FeeCampaignService;
import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/fee-campaigns")
public class FeeCampaignController {
    private final FeeCampaignService service;

    public FeeCampaignController(FeeCampaignService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CampaignResponse create(@Valid @RequestBody CampaignRequest request, Principal principal) {
        return service.create(request, principal.getName());
    }

    @GetMapping
    public List<CampaignResponse> list() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public CampaignResponse get(@PathVariable Long id) {
        return service.findById(id);
    }

    @GetMapping("/{id}/charges")
    public List<ChargeResponse> charges(@PathVariable Long id) { return service.findCharges(id); }

    @PatchMapping("/{id}/status")
    public CampaignResponse status(@PathVariable Long id, @Valid @RequestBody StatusRequest r) {
        return service.changeStatus(id, r.status());
    }
}

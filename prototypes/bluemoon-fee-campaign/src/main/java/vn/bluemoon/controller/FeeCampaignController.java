package vn.bluemoon.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import vn.bluemoon.dto.*;
import vn.bluemoon.service.FeeCampaignService;
import java.util.List;

@RestController
@RequestMapping("/api/fee-campaigns")
@RequiredArgsConstructor
public class FeeCampaignController {
    private final FeeCampaignService service;

    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public CampaignResponse create(@Valid @RequestBody CampaignRequest r) { return service.create(r); }

    @GetMapping
    public List<CampaignResponse> list() { return service.findAll(); }

    @GetMapping("/{id}")
    public CampaignResponse get(@PathVariable Long id) { return service.findById(id); }

    @GetMapping("/{id}/charges")
    public List<ChargeResponse> charges(@PathVariable Long id) { return service.findCharges(id); }

    @PatchMapping("/{id}/status")
    public CampaignResponse status(@PathVariable Long id, @Valid @RequestBody StatusRequest r) {
        return service.changeStatus(id, r.status());
    }
}

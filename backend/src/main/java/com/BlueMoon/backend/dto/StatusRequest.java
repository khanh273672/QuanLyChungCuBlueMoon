package com.BlueMoon.backend.dto;

import jakarta.validation.constraints.NotNull;
import com.BlueMoon.backend.model.CampaignStatus;

public record StatusRequest(@NotNull CampaignStatus status) {}

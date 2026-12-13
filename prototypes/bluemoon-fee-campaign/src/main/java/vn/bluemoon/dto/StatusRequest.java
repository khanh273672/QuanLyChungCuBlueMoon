package vn.bluemoon.dto;

import jakarta.validation.constraints.NotNull;
import vn.bluemoon.entity.CampaignStatus;

public record StatusRequest(@NotNull CampaignStatus status) {}

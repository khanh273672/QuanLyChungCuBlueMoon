package com.BlueMoon.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record CampaignUpdateRequest(@NotBlank @Size(max = 180) String name,
                                    @NotNull LocalDate startDate,
                                    LocalDate endDate,
                                    DueDateUpdate dueDateUpdate) {
    // Omit dueDateUpdate to keep existing charge deadlines. A null date clears them.
    public record DueDateUpdate(LocalDate date) {}
}

package com.BlueMoon.backend.dto;

import jakarta.validation.constraints.*;
import com.BlueMoon.backend.model.FeeCategory;
import com.BlueMoon.backend.model.PricingMethod;
import java.math.BigDecimal;

/** pricingMethod bỏ trống = PER_APARTMENT. */
public record FeeTypeRequest(
        @NotBlank @Size(max = 150) String name,
        @NotNull FeeCategory category,
        @PositiveOrZero @Digits(integer = 14, fraction = 4) BigDecimal unitPrice,
        @NotNull Boolean mandatory,
        PricingMethod pricingMethod,
        @Size(max = 500) String description) {}

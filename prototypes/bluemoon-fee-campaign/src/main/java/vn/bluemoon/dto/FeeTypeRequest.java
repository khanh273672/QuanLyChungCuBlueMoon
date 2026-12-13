package vn.bluemoon.dto;

import jakarta.validation.constraints.*;
import vn.bluemoon.entity.FeeCategory;
import vn.bluemoon.entity.PricingMethod;
import java.math.BigDecimal;

/** pricingMethod bỏ trống = PER_APARTMENT. */
public record FeeTypeRequest(
        @NotBlank @Size(max = 100) String name,
        @NotNull FeeCategory category,
        @PositiveOrZero BigDecimal unitPrice,
        @NotNull Boolean mandatory,
        PricingMethod pricingMethod,
        @Size(max = 255) String description) {}

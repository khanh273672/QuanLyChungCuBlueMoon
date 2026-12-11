package vn.bluemoon.dto;

import jakarta.validation.constraints.*;
import vn.bluemoon.entity.FeeCategory;
import java.math.BigDecimal;

public record FeeTypeRequest(
        @NotBlank @Size(max = 100) String name,
        @NotNull FeeCategory category,
        @PositiveOrZero BigDecimal unitPrice,
        @NotNull Boolean mandatory,
        @Size(max = 255) String description) {}

package com.BlueMoon.backend.dto;

import com.BlueMoon.backend.model.FeeCategory;
import com.BlueMoon.backend.model.FeeType;
import com.BlueMoon.backend.model.PricingMethod;
import java.math.BigDecimal;

public record FeeTypeResponse(Long id, String name, FeeCategory category, BigDecimal unitPrice,
                              boolean mandatory, PricingMethod pricingMethod, String description) {
    public static FeeTypeResponse from(FeeType t) {
        return new FeeTypeResponse(t.getId(), t.getName(), t.getCategory(), t.getUnitPrice(),
                t.getIsMandatory(), t.getPricingMethod(), t.getDescription());
    }
}

package com.BlueMoon.backend.dto;

import com.BlueMoon.backend.model.FeeCategory;
import com.BlueMoon.backend.model.FeeType;
import com.BlueMoon.backend.model.PricingMethod;
import java.math.BigDecimal;

public record FeeTypeResponse(Long id, String name, FeeCategory category, BigDecimal unitPrice,
                              boolean mandatory, PricingMethod pricingMethod, String description,
                              String unitPriceExact, boolean usedByCampaigns) {
    public static FeeTypeResponse from(FeeType type, boolean usedByCampaigns) {
        BigDecimal price = type.getUnitPrice();
        return new FeeTypeResponse(type.getId(), type.getName(), type.getCategory(), price,
                type.getIsMandatory(), type.getPricingMethod(), type.getDescription(),
                price == null ? null : price.stripTrailingZeros().toPlainString(), usedByCampaigns);
    }
}

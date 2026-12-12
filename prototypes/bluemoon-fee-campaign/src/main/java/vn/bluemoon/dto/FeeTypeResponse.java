package vn.bluemoon.dto;

import vn.bluemoon.entity.FeeCategory;
import vn.bluemoon.entity.FeeType;
import vn.bluemoon.entity.PricingMethod;
import java.math.BigDecimal;

public record FeeTypeResponse(Long id, String name, FeeCategory category, BigDecimal unitPrice,
                              boolean mandatory, PricingMethod pricingMethod, String description) {
    public static FeeTypeResponse from(FeeType t) {
        return new FeeTypeResponse(t.getId(), t.getName(), t.getCategory(), t.getUnitPrice(),
                t.isMandatory(), t.getPricingMethod(), t.getDescription());
    }
}

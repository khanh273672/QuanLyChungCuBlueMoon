package com.BlueMoon.backend.dto;

import com.BlueMoon.backend.model.ApartmentCharge;
import java.math.BigDecimal;
import java.time.LocalDate;

public record ChargeResponse(Long id, Long apartmentId, String apartmentCode,
                             BigDecimal amountDue, LocalDate dueDate) {
    public static ChargeResponse from(ApartmentCharge ch) {
        return new ChargeResponse(ch.getId(), ch.getApartment().getId(),
                ch.getApartment().getApartmentCode(), ch.getAmountDue(), ch.getDueDate());
    }
}

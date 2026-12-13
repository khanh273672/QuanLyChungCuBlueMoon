package com.BlueMoon.backend.dto;

import com.BlueMoon.backend.model.Payment;

public record PaymentListItem(Long id, String receiptNo, String apartmentCode, String amount, String method,
                              String status) {
    public static PaymentListItem from(Payment payment) {
        return new PaymentListItem(payment.getId(), payment.getReceiptNo(),
                payment.getCharge().getApartment().getApartmentCode(), payment.getAmount().toPlainString(),
                payment.getMethod(), payment.getStatus());
    }
}

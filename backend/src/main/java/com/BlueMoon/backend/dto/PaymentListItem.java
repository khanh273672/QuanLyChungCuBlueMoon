package com.BlueMoon.backend.dto;

import com.BlueMoon.backend.model.Payment;

public record PaymentListItem(Long id, String receiptNo, String apartmentCode, String amount, String method,
                              String status, boolean residentSubmitted, String transactionRef) {
    public static PaymentListItem from(Payment payment) {
        return new PaymentListItem(payment.getId(), payment.getReceiptNo(),
                payment.getCharge().getApartment().getApartmentCode(), payment.getAmount().toPlainString(),
                payment.getMethod(), payment.getStatus(), "RESIDENT".equals(payment.getRecordedBy().getRole()),
                payment.getOriginalTransactionRef());
    }
}

package vn.bluemoon.service;

/**
 * Cổng sang module Payment. Khi ghép: cài đặt bằng truy vấn bảng payments
 * (có khoản nộp CONFIRMED thuộc các apartment_charges của đợt).
 */
public interface PaymentLookup {
    boolean hasConfirmedPayment(Long campaignId);
}

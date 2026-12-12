package vn.bluemoon.service;

import org.springframework.stereotype.Component;

/** Bản tạm cho prototype (chưa có bảng payments). XÓA khi ghép với Payment của nhóm. */
@Component
public class NoPaymentLookup implements PaymentLookup {
    @Override
    public boolean hasConfirmedPayment(Long campaignId) { return false; }
}

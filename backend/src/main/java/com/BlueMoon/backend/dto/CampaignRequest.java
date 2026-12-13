package com.BlueMoon.backend.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Người tạo đợt KHÔNG nằm trong request: lấy từ tài khoản quản trị đang đăng nhập.
 * <p>
 * Phí bắt buộc: amountDue là đơn giá ghi đè (bỏ trống = dùng unitPrice của loại phí).
 * Loại PER_APARTMENT: đơn giá = số tiền mỗi căn. Loại PER_M2: đơn giá/m², số tiền = đơn giá × diện tích căn.
 * apartmentIds để trống = tất cả căn.
 * Đóng góp tự nguyện: không gửi amountDue và apartmentIds.
 */
public record CampaignRequest(
        @NotNull Long feeTypeId,
        @NotBlank @Size(max = 180) String name,
        @NotNull LocalDate startDate,
        LocalDate endDate,
        LocalDate dueDate,
        @Positive @Digits(integer = 14, fraction = 4) BigDecimal amountDue,
        List<Long> apartmentIds) {}

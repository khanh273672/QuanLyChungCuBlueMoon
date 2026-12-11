package vn.bluemoon.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Phí bắt buộc: amountDue (hoặc unitPrice của loại phí) + apartmentIds (để trống = tất cả căn).
 * Đóng góp tự nguyện: không gửi amountDue và apartmentIds.
 */
public record CampaignRequest(
        @NotNull Long feeTypeId,
        @NotNull Long createdBy,
        @NotBlank @Size(max = 150) String name,
        @NotNull LocalDate startDate,
        LocalDate endDate,
        LocalDate dueDate,
        @Positive BigDecimal amountDue,
        List<Long> apartmentIds) {}

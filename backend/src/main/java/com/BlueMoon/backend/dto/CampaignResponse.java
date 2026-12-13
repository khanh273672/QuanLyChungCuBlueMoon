package com.BlueMoon.backend.dto;

import com.BlueMoon.backend.model.CampaignStatus;
import com.BlueMoon.backend.model.FeeCampaign;
import java.time.LocalDate;

public record CampaignResponse(Long id, Long feeTypeId, String feeTypeName, boolean mandatory,
                               Long createdBy, String name, LocalDate startDate, LocalDate endDate,
                               CampaignStatus status, long chargeCount) {
    public static CampaignResponse from(FeeCampaign c, long chargeCount) {
        return new CampaignResponse(c.getId(), c.getFeeType().getId(), c.getFeeType().getName(),
                c.getFeeType().getIsMandatory(), c.getCreatedBy().getId(), c.getName(),
                c.getStartDate(), c.getEndDate(), c.getStatus(), chargeCount);
    }
}

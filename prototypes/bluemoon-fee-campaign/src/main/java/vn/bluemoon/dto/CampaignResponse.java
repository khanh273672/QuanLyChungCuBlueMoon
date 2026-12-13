package vn.bluemoon.dto;

import vn.bluemoon.entity.CampaignStatus;
import vn.bluemoon.entity.FeeCampaign;
import java.time.LocalDate;

public record CampaignResponse(Long id, Long feeTypeId, String feeTypeName, boolean mandatory,
                               Long createdBy, String name, LocalDate startDate, LocalDate endDate,
                               CampaignStatus status, long chargeCount) {
    public static CampaignResponse from(FeeCampaign c, long chargeCount) {
        return new CampaignResponse(c.getId(), c.getFeeType().getId(), c.getFeeType().getName(),
                c.getFeeType().isMandatory(), c.getCreatedBy().getId(), c.getName(),
                c.getStartDate(), c.getEndDate(), c.getStatus(), chargeCount);
    }
}

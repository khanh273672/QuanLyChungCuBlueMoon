package com.BlueMoon.backend.service;

import com.BlueMoon.backend.dto.FeeTypeRequest;
import com.BlueMoon.backend.dto.FeeTypeResponse;
import com.BlueMoon.backend.model.FeeCategory;
import com.BlueMoon.backend.model.FeeType;
import com.BlueMoon.backend.model.PricingMethod;
import com.BlueMoon.backend.repository.FeeCampaignRepository;
import com.BlueMoon.backend.repository.FeeTypeRepository;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Set;

@Service
public class FeeTypeService {
    private final FeeTypeRepository repo;
    private final FeeCampaignRepository campaigns;

    public FeeTypeService(FeeTypeRepository repo, FeeCampaignRepository campaigns) {
        this.repo = repo;
        this.campaigns = campaigns;
    }

    @Transactional
    public FeeTypeResponse create(FeeTypeRequest r) {
        FeeType type = new FeeType();
        applyRequest(type, r);
        return FeeTypeResponse.from(repo.save(type), false);
    }

    @Transactional
    public FeeTypeResponse update(Long id, FeeTypeRequest request) {
        FeeType type = repo.findByIdForUpdate(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy loại phí"));
        boolean usedByCampaigns = campaigns.existsByFeeTypeId(id);
        if (usedByCampaigns && (type.getCategory() != request.category()
                || !type.getIsMandatory().equals(request.mandatory()))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Không thể đổi nhóm của loại phí đã được dùng trong đợt thu");
        }
        applyRequest(type, request);
        return FeeTypeResponse.from(type, usedByCampaigns);
    }

    private void applyRequest(FeeType type, FeeTypeRequest r) {
        // Quy ước ERD: CONTRIBUTION đi cùng is_mandatory = false; các loại còn lại là bắt buộc.
        boolean contribution = r.category() == FeeCategory.CONTRIBUTION;
        if (contribution == r.mandatory()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, contribution
                    ? "Loại CONTRIBUTION phải là khoản tự nguyện (mandatory = false)"
                    : "Phí dịch vụ/quản lý/gửi xe/tiện ích phải là khoản bắt buộc (mandatory = true)");
        }
        PricingMethod method = r.pricingMethod() != null ? r.pricingMethod() : PricingMethod.PER_APARTMENT;
        if (contribution && method == PricingMethod.PER_M2) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Khoản tự nguyện không tính theo m²");
        }
        type.setName(r.name().trim());
        type.setCategory(r.category());
        type.setUnitPrice(r.unitPrice());
        type.setIsMandatory(r.mandatory());
        type.setPricingMethod(method);
        type.setDescription(r.description() == null ? "" : r.description().trim());
    }

    @Transactional(readOnly = true)
    public List<FeeTypeResponse> findAll() {
        Set<Long> usedIds = campaigns.findUsedFeeTypeIds();
        return repo.findAll(Sort.by("id")).stream()
                .map(type -> FeeTypeResponse.from(type, usedIds.contains(type.getId())))
                .toList();
    }
}

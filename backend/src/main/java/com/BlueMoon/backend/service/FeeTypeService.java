package com.BlueMoon.backend.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.BlueMoon.backend.dto.FeeTypeRequest;
import com.BlueMoon.backend.dto.FeeTypeResponse;
import com.BlueMoon.backend.model.FeeCategory;
import com.BlueMoon.backend.model.FeeType;
import com.BlueMoon.backend.model.PricingMethod;
import org.springframework.web.server.ResponseStatusException;
import com.BlueMoon.backend.repository.FeeTypeRepository;
import java.util.List;

@Service
public class FeeTypeService {
    private final FeeTypeRepository repo;

    public FeeTypeService(FeeTypeRepository repo) {
        this.repo = repo;
    }

    @Transactional
    public FeeTypeResponse create(FeeTypeRequest r) {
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
        FeeType t = new FeeType();
        t.setName(r.name().trim());
        t.setCategory(r.category());
        t.setUnitPrice(r.unitPrice());
        t.setIsMandatory(r.mandatory());
        t.setPricingMethod(method);
        t.setDescription(r.description() == null ? "" : r.description().trim());
        return FeeTypeResponse.from(repo.save(t));
    }

    @Transactional(readOnly = true)
    public List<FeeTypeResponse> findAll() {
        return repo.findAll().stream().map(FeeTypeResponse::from).toList();
    }
}

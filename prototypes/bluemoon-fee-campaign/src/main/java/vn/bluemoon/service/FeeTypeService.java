package vn.bluemoon.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.bluemoon.dto.FeeTypeRequest;
import vn.bluemoon.dto.FeeTypeResponse;
import vn.bluemoon.entity.FeeCategory;
import vn.bluemoon.entity.FeeType;
import vn.bluemoon.entity.PricingMethod;
import vn.bluemoon.exception.BadRequestException;
import vn.bluemoon.repository.FeeTypeRepository;
import java.util.List;

@Service
@RequiredArgsConstructor
public class FeeTypeService {
    private final FeeTypeRepository repo;

    @Transactional
    public FeeTypeResponse create(FeeTypeRequest r) {
        // Quy ước ERD: CONTRIBUTION đi cùng is_mandatory = false; các loại còn lại là bắt buộc.
        boolean contribution = r.category() == FeeCategory.CONTRIBUTION;
        if (contribution == r.mandatory()) {
            throw new BadRequestException(contribution
                    ? "Loại CONTRIBUTION phải là khoản tự nguyện (mandatory = false)"
                    : "Phí dịch vụ/quản lý/gửi xe/tiện ích phải là khoản bắt buộc (mandatory = true)");
        }
        PricingMethod method = r.pricingMethod() != null ? r.pricingMethod() : PricingMethod.PER_APARTMENT;
        if (contribution && method == PricingMethod.PER_M2) {
            throw new BadRequestException("Khoản tự nguyện không tính theo m²");
        }
        FeeType t = new FeeType();
        t.setName(r.name().trim());
        t.setCategory(r.category());
        t.setUnitPrice(r.unitPrice());
        t.setMandatory(r.mandatory());
        t.setPricingMethod(method);
        t.setDescription(r.description());
        return FeeTypeResponse.from(repo.save(t));
    }

    @Transactional(readOnly = true)
    public List<FeeTypeResponse> findAll() {
        return repo.findAll().stream().map(FeeTypeResponse::from).toList();
    }
}

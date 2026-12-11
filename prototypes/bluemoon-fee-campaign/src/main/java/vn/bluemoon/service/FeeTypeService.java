package vn.bluemoon.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.bluemoon.dto.FeeTypeRequest;
import vn.bluemoon.dto.FeeTypeResponse;
import vn.bluemoon.entity.FeeCategory;
import vn.bluemoon.entity.FeeType;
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
                    : "Phí dịch vụ/quản lý/gửi xe/thu hộ phải là khoản bắt buộc (mandatory = true)");
        }
        FeeType t = new FeeType();
        t.setName(r.name().trim());
        t.setCategory(r.category());
        t.setUnitPrice(r.unitPrice());
        t.setMandatory(r.mandatory());
        t.setDescription(r.description());
        return FeeTypeResponse.from(repo.save(t));
    }

    @Transactional(readOnly = true)
    public List<FeeTypeResponse> findAll() {
        return repo.findAll().stream().map(FeeTypeResponse::from).toList();
    }
}

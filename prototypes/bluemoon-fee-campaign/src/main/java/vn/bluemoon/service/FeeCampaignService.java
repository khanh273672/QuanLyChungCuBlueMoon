package vn.bluemoon.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.bluemoon.dto.CampaignRequest;
import vn.bluemoon.dto.CampaignResponse;
import vn.bluemoon.dto.ChargeResponse;
import vn.bluemoon.entity.*;
import vn.bluemoon.exception.BadRequestException;
import vn.bluemoon.exception.ConflictException;
import vn.bluemoon.exception.NotFoundException;
import vn.bluemoon.repository.*;
import vn.bluemoon.security.CurrentUserProvider;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class FeeCampaignService {
    private final FeeCampaignRepository campaignRepo;
    private final FeeTypeRepository typeRepo;
    private final ApartmentRepository apartmentRepo;
    private final ApartmentChargeRepository chargeRepo;
    private final CurrentUserProvider currentUser;
    private final PaymentLookup paymentLookup;

    /** Bước 2 + 3 của luồng: lập đợt thu, rồi (với phí bắt buộc) tạo khoản cho từng căn. */
    @Transactional
    public CampaignResponse create(CampaignRequest r) {
        FeeType type = typeRepo.findById(r.feeTypeId())
                .orElseThrow(() -> new NotFoundException("Không tìm thấy loại khoản thu " + r.feeTypeId()));
        User creator = currentUser.currentAdmin();
        if (r.endDate() != null && r.endDate().isBefore(r.startDate())) {
            throw new BadRequestException("Ngày kết thúc phải sau hoặc bằng ngày bắt đầu");
        }

        List<Apartment> apartments = List.of();
        List<BigDecimal> amounts = List.of();
        if (type.isMandatory()) {
            BigDecimal unit = r.amountDue() != null ? r.amountDue() : type.getUnitPrice();
            if (unit == null || unit.signum() <= 0) {
                throw new BadRequestException("Phí bắt buộc cần amountDue > 0 (hoặc loại phí có unitPrice)");
            }
            apartments = resolveApartments(r.apartmentIds());
            amounts = apartments.stream().map(a -> amountFor(type, unit, a)).toList();
        } else if (r.amountDue() != null || (r.apartmentIds() != null && !r.apartmentIds().isEmpty())) {
            throw new BadRequestException(
                    "Đợt đóng góp tự nguyện không tạo khoản trước: bỏ amountDue và apartmentIds");
        }

        FeeCampaign c = new FeeCampaign();
        c.setFeeType(type);
        c.setCreatedBy(creator);
        c.setName(r.name().trim());
        c.setStartDate(r.startDate());
        c.setEndDate(r.endDate());
        c.setStatus(CampaignStatus.OPEN);
        c = campaignRepo.save(c);

        List<ApartmentCharge> charges = new ArrayList<>();
        for (int i = 0; i < apartments.size(); i++) {
            ApartmentCharge ch = new ApartmentCharge();
            ch.setCampaign(c);
            ch.setApartment(apartments.get(i));
            ch.setAmountDue(amounts.get(i));
            ch.setDueDate(r.dueDate());
            charges.add(ch);
        }
        chargeRepo.saveAll(charges);

        return CampaignResponse.from(c, charges.size());
    }

    @Transactional(readOnly = true)
    public List<CampaignResponse> findAll() {
        return campaignRepo.findAllWithDetails().stream()
                .map(c -> CampaignResponse.from(c, chargeRepo.countByCampaignId(c.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public CampaignResponse findById(Long id) {
        FeeCampaign c = getCampaign(id);
        return CampaignResponse.from(c, chargeRepo.countByCampaignId(id));
    }

    @Transactional(readOnly = true)
    public List<ChargeResponse> findCharges(Long campaignId) {
        getCampaign(campaignId);
        return chargeRepo.findByCampaignIdWithApartment(campaignId).stream()
                .map(ChargeResponse::from).toList();
    }

    /**
     * Chỉ cho OPEN -> CLOSED / CANCELLED.
     * Không cho CANCELLED nếu đợt đã có khoản nộp CONFIRMED (dùng CLOSED để đóng đợt).
     */
    @Transactional
    public CampaignResponse changeStatus(Long id, CampaignStatus target) {
        FeeCampaign c = getCampaign(id);
        if (c.getStatus() != CampaignStatus.OPEN || target == CampaignStatus.OPEN) {
            throw new BadRequestException("Chỉ chuyển được từ OPEN sang CLOSED hoặc CANCELLED");
        }
        if (target == CampaignStatus.CANCELLED && paymentLookup.hasConfirmedPayment(id)) {
            throw new ConflictException("Đợt thu đã có khoản nộp được xác nhận, không thể hủy; hãy đóng đợt (CLOSED)");
        }
        c.setStatus(target);
        return CampaignResponse.from(c, chargeRepo.countByCampaignId(id));
    }

    /** PER_APARTMENT: đơn giá; PER_M2: đơn giá × diện tích căn, làm tròn về đồng. */
    private BigDecimal amountFor(FeeType type, BigDecimal unit, Apartment a) {
        if (type.getPricingMethod() != PricingMethod.PER_M2) return unit;
        if (a.getArea() == null || a.getArea().signum() <= 0) {
            throw new BadRequestException("Căn " + a.getApartmentCode() + " chưa có diện tích hợp lệ để tính phí theo m²");
        }
        BigDecimal amount = unit.multiply(a.getArea()).setScale(0, RoundingMode.HALF_UP);
        if (amount.signum() <= 0) {
            throw new BadRequestException("Số tiền căn " + a.getApartmentCode() + " tính ra không dương");
        }
        return amount;
    }

    private FeeCampaign getCampaign(Long id) {
        return campaignRepo.findByIdWithDetails(id)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy đợt thu " + id));
    }

    /** apartmentIds trống/null = áp dụng cho tất cả căn. */
    private List<Apartment> resolveApartments(List<Long> ids) {
        List<Apartment> list;
        if (ids == null || ids.isEmpty()) {
            list = apartmentRepo.findAll();
        } else {
            List<Long> distinct = ids.stream().distinct().toList();
            list = apartmentRepo.findAllById(distinct);
            if (list.size() != distinct.size()) {
                throw new BadRequestException("Có mã căn không tồn tại trong danh sách apartmentIds");
            }
        }
        if (list.isEmpty()) throw new BadRequestException("Không có căn nào để áp dụng");
        return list;
    }
}

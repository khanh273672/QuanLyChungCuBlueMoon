package com.BlueMoon.backend.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.BlueMoon.backend.dto.CampaignRequest;
import com.BlueMoon.backend.dto.CampaignResponse;
import com.BlueMoon.backend.dto.CampaignUpdateRequest;
import com.BlueMoon.backend.dto.ChargeResponse;
import com.BlueMoon.backend.model.*;
import org.springframework.web.server.ResponseStatusException;
import com.BlueMoon.backend.repository.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Service
public class FeeCampaignService {
    private final FeeCampaignRepository campaignRepo;
    private final FeeTypeRepository typeRepo;
    private final ApartmentRepository apartmentRepo;
    private final ApartmentChargeRepository chargeRepo;
    private final UserRepository userRepo;

    public FeeCampaignService(FeeCampaignRepository campaignRepo, FeeTypeRepository typeRepo,
                              ApartmentRepository apartmentRepo, ApartmentChargeRepository chargeRepo,
                              UserRepository userRepo) {
        this.campaignRepo = campaignRepo;
        this.typeRepo = typeRepo;
        this.apartmentRepo = apartmentRepo;
        this.chargeRepo = chargeRepo;
        this.userRepo = userRepo;
    }

    /** Bước 2 + 3 của luồng: lập đợt thu, rồi (với phí bắt buộc) tạo khoản cho từng căn. */
    @Transactional
    public CampaignResponse create(CampaignRequest r, String username) {
        FeeType type = typeRepo.findByIdForUpdate(r.feeTypeId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy loại khoản thu " + r.feeTypeId()));
        validatePeriod(r.startDate(), r.endDate());

        List<Apartment> apartments = List.of();
        List<BigDecimal> amounts = List.of();
        if (type.getIsMandatory()) {
            BigDecimal unit = r.amountDue() != null ? r.amountDue() : type.getUnitPrice();
            if (unit == null || unit.signum() <= 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Phí bắt buộc cần amountDue > 0 (hoặc loại phí có unitPrice)");
            }
            apartments = resolveApartments(r.apartmentIds());
            amounts = apartments.stream().map(a -> amountFor(type, unit, a)).toList();
        } else if (r.amountDue() != null || (r.apartmentIds() != null && !r.apartmentIds().isEmpty())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Đợt đóng góp tự nguyện không tạo khoản trước: bỏ amountDue và apartmentIds");
        }

        FeeCampaign c = openCampaign(type, username, r.name(), r.startDate(), r.endDate());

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

    FeeCampaign openCampaign(FeeType type, String username, String name, LocalDate startDate, LocalDate endDate) {
        User creator = userRepo.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Tài khoản không tồn tại"));
        FeeCampaign campaign = new FeeCampaign();
        campaign.setFeeType(type);
        campaign.setCreatedBy(creator);
        campaign.setName(name.strip());
        campaign.setStartDate(startDate);
        campaign.setEndDate(endDate);
        campaign.setStatus(CampaignStatus.OPEN);
        return campaignRepo.save(campaign);
    }

    @Transactional(readOnly = true)
    public List<CampaignResponse> findAll() {
        return campaignRepo.findAllWithFeeType().stream()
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

    @Transactional
    public CampaignResponse update(Long id, CampaignUpdateRequest request) {
        FeeCampaign campaign = getCampaignForUpdate(id);
        if (campaign.getStatus() != CampaignStatus.OPEN) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Chỉ sửa được đợt thu đang mở");
        }
        validatePeriod(request.startDate(), request.endDate());
        LocalDate dueDate = request.dueDateUpdate() == null ? null : request.dueDateUpdate().date();
        boolean periodChanged = !Objects.equals(campaign.getStartDate(), request.startDate())
                || !Objects.equals(campaign.getEndDate(), request.endDate());
        if ((periodChanged || (dueDate != null && dueDate.isBefore(request.startDate())))
                && chargeRepo.countMonthlyBillingItems(id) > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Kỳ đã lập phí được giữ nguyên. Hạn đóng phải từ ngày đầu kỳ.");
        }
        if (request.dueDateUpdate() != null && !campaign.getFeeType().getIsMandatory()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Đợt đóng góp tự nguyện không có hạn đóng theo căn");
        }

        campaign.setName(request.name().strip());
        campaign.setStartDate(request.startDate());
        campaign.setEndDate(request.endDate());
        if (request.dueDateUpdate() != null) {
            chargeRepo.updateDueDate(id, request.dueDateUpdate().date());
        }
        return CampaignResponse.from(campaign, chargeRepo.countByCampaignId(id));
    }

    private static void validatePeriod(LocalDate startDate, LocalDate endDate) {
        if (endDate != null && endDate.isBefore(startDate)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ngày kết thúc phải sau hoặc bằng ngày bắt đầu");
        }
    }

    /**
     * Chỉ cho OPEN -> CLOSED. Đợt DRAFT (dữ liệu chung) chỉ để đọc, không đóng/sửa trạng thái qua API này.
     */
    @Transactional
    public CampaignResponse changeStatus(Long id, CampaignStatus target) {
        FeeCampaign c = getCampaignForUpdate(id);
        if (c.getStatus() != CampaignStatus.OPEN || target != CampaignStatus.CLOSED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Chỉ chuyển được từ OPEN sang CLOSED");
        }
        c.setStatus(target);
        return CampaignResponse.from(c, chargeRepo.countByCampaignId(id));
    }

    /** PER_APARTMENT: đơn giá; PER_M2: đơn giá × diện tích căn, làm tròn về đồng. */
    private BigDecimal amountFor(FeeType type, BigDecimal unit, Apartment a) {
        BigDecimal amount = unit;
        if (type.getPricingMethod() == PricingMethod.PER_M2) {
            if (a.getArea() == null || a.getArea().signum() <= 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Căn " + a.getApartmentCode() + " chưa có diện tích hợp lệ để tính phí theo m²");
            }
            amount = unit.multiply(a.getArea());
        }
        amount = amount.setScale(0, RoundingMode.HALF_UP);
        if (amount.signum() <= 0 || amount.precision() > 18) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Số tiền của căn " + a.getApartmentCode() + " nằm ngoài phạm vi hợp lệ");
        }
        return amount;
    }

    private FeeCampaign getCampaign(Long id) {
        return campaignRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy đợt thu " + id));
    }

    private FeeCampaign getCampaignForUpdate(Long id) {
        return campaignRepo.findByIdForUpdate(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy đợt thu " + id));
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
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Có mã căn không tồn tại trong danh sách apartmentIds");
            }
        }
        if (list.isEmpty()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Không có căn nào để áp dụng");
        return list;
    }
}

package com.BlueMoon.backend.service;

import com.BlueMoon.backend.dto.CreatePaymentRequest;
import com.BlueMoon.backend.dto.PaymentListItem;
import com.BlueMoon.backend.dto.PaymentResponse;
import com.BlueMoon.backend.model.Apartment;
import com.BlueMoon.backend.model.ApartmentCharge;
import com.BlueMoon.backend.model.CampaignStatus;
import com.BlueMoon.backend.model.FeeCampaign;
import com.BlueMoon.backend.model.FeeCategory;
import com.BlueMoon.backend.model.Payment;
import com.BlueMoon.backend.model.User;
import com.BlueMoon.backend.repository.ApartmentChargeRepository;
import com.BlueMoon.backend.repository.ApartmentRepository;
import com.BlueMoon.backend.repository.FeeCampaignRepository;
import com.BlueMoon.backend.repository.PaymentRepository;
import com.BlueMoon.backend.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Service
public class PaymentService {
    private static final List<String> RESERVED_STATUSES = List.of("PENDING", "CONFIRMED");
    private static final List<String> COLLECTED_STATUSES = List.of("CONFIRMED");

    private final PaymentRepository paymentRepository;
    private final ApartmentChargeRepository apartmentChargeRepository;
    private final FeeCampaignRepository feeCampaignRepository;
    private final ApartmentRepository apartmentRepository;
    private final UserRepository userRepository;

    public PaymentService(
            PaymentRepository paymentRepository,
            ApartmentChargeRepository apartmentChargeRepository,
            FeeCampaignRepository feeCampaignRepository,
            ApartmentRepository apartmentRepository,
            UserRepository userRepository
    ) {
        this.paymentRepository = paymentRepository;
        this.apartmentChargeRepository = apartmentChargeRepository;
        this.feeCampaignRepository = feeCampaignRepository;
        this.apartmentRepository = apartmentRepository;
        this.userRepository = userRepository;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public PaymentResponse recordPayment(CreatePaymentRequest request, String username) {
        if (request.getAmount() == null || request.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Số tiền nộp phải lớn hơn 0");
        }
        if (request.getAmount().stripTrailingZeros().scale() > 0) {
            throw new IllegalArgumentException("Số tiền nộp phải là số nguyên đồng");
        }
        if (request.getReceiptNo() == null || request.getReceiptNo().isBlank()) {
            throw new IllegalArgumentException("Mã biên nhận không được để trống");
        }
        if (request.getMethod() == null || request.getMethod().isBlank()) {
            throw new IllegalArgumentException("Phương thức thanh toán không được để trống");
        }

        if (request.getCampaignId() == null || request.getApartmentId() == null) {
            throw new IllegalArgumentException("Cần chọn đợt thu và căn hộ");
        }

        FeeCampaign campaign = feeCampaignRepository.findByIdForUpdate(request.getCampaignId())
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đợt thu"));

        Optional<PaymentResponse> existingPayment = findRecordedPayment(request);
        if (existingPayment.isPresent()) {
            return existingPayment.get();
        }

        if (campaign.getStatus() != CampaignStatus.OPEN) {
            throw new IllegalArgumentException("Chỉ ghi nhận khoản thu mới khi đợt thu đang mở");
        }

        Apartment apartment = apartmentRepository.findById(request.getApartmentId())
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy căn hộ"));

        User recorder = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Tài khoản không tồn tại"));

        ApartmentCharge charge = apartmentChargeRepository
                .findByCampaignIdAndApartmentId(campaign.getId(), apartment.getId())
                .orElseGet(() -> {
                    boolean isContribution = campaign.getFeeType().getCategory() == FeeCategory.CONTRIBUTION
                            && Boolean.FALSE.equals(campaign.getFeeType().getIsMandatory());
                    if (!isContribution) {
                        throw new IllegalArgumentException("Căn hộ chưa được phân bổ khoản phí bắt buộc cho đợt này");
                    }
                    ApartmentCharge newCharge = new ApartmentCharge();
                    newCharge.setCampaign(campaign);
                    newCharge.setApartment(apartment);
                    newCharge.setAmountDue(null);
                    return apartmentChargeRepository.save(newCharge);
                });

        return toResponse(savePendingPayment(charge, recorder, request.getReceiptNo().trim(), request.getAmount(),
                request.getMethod().trim(), normalizeTransactionRef(request.getTransactionRef())));
    }

    Payment savePendingPayment(ApartmentCharge charge, User recorder, String receipt, BigDecimal amount,
                               String method, String transactionRef) {
        requireAvailableBalance(charge, amount, RESERVED_STATUSES,
                "Số tiền vượt mức có thể thu sau khi tính các khoản đang chờ xác nhận");
        Payment payment = new Payment();
        payment.setCharge(charge);
        payment.setRecordedBy(recorder);
        payment.setReceiptNo(receipt);
        payment.setAmount(amount);
        payment.setMethod(method);
        payment.setStatus("PENDING");
        payment.setTransactionRef(transactionRef);
        return paymentRepository.save(payment);
    }

    private void requireAvailableBalance(ApartmentCharge charge, BigDecimal amount, List<String> statuses,
                                         String message) {
        BigDecimal due = charge.getAmountDue();
        // A voluntary contribution has no fixed amount due.
        if (due != null && paymentRepository.sumForCharge(charge.getId(), statuses).add(amount).compareTo(due) > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, message);
        }
    }

    @Transactional(readOnly = true)
    public Optional<PaymentResponse> findRecordedPayment(CreatePaymentRequest request) {
        String transactionRef = normalizeTransactionRef(request.getTransactionRef());
        // Read the reference first so a concurrent retry can still return the original receipt.
        boolean referenceInUse = transactionRef != null && paymentRepository.existsByTransactionRef(transactionRef);
        var existingPayment = paymentRepository.findByReceiptNo(request.getReceiptNo().trim()).map(payment -> {
            ApartmentCharge charge = payment.getCharge();
            if (!Objects.equals(charge.getCampaign().getId(), request.getCampaignId())
                    || !Objects.equals(charge.getApartment().getId(), request.getApartmentId())
                    || payment.getAmount().compareTo(request.getAmount()) != 0
                    || !payment.getMethod().equalsIgnoreCase(request.getMethod().trim())
                    || !Objects.equals(payment.getOriginalTransactionRef(), transactionRef)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Mã biên nhận đã được dùng cho khoản thu khác");
            }
            return toResponse(payment);
        });
        if (existingPayment.isEmpty() && referenceInUse) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Mã giao dịch đã được sử dụng");
        }
        return existingPayment;
    }

    private String normalizeTransactionRef(String reference) {
        return reference == null || reference.isBlank() ? null : reference.trim();
    }

    @Transactional(readOnly = true)
    public List<PaymentListItem> findForCampaign(Long campaignId) {
        if (!feeCampaignRepository.existsById(campaignId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy đợt thu");
        }
        return paymentRepository.findForCampaign(campaignId).stream().map(PaymentListItem::from).toList();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public PaymentResponse confirmPayment(Long paymentId) {
        Payment payment = lockPayment(paymentId);

        if ("CONFIRMED".equalsIgnoreCase(payment.getStatus())) {
            return toResponse(payment);
        }
        if (!"PENDING".equalsIgnoreCase(payment.getStatus())) {
            throw new IllegalArgumentException("Chỉ có thể xác nhận khoản thu đang chờ xác nhận.");
        }
        if (payment.getCharge().getCampaign().getStatus() == CampaignStatus.DRAFT) {
            throw new IllegalArgumentException("Không thể xác nhận khoản thu của đợt nháp.");
        }
        requireAvailableBalance(payment.getCharge(), payment.getAmount(), COLLECTED_STATUSES,
                "Không thể xác nhận vì số tiền vượt phần phí còn phải thu");

        payment.setStatus("CONFIRMED");
        if (payment.getPaidAt() == null) {
            payment.setPaidAt(LocalDateTime.now());
        }
        return toResponse(paymentRepository.save(payment));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public PaymentResponse rejectResidentPayment(Long paymentId) {
        Payment payment = lockPayment(paymentId);
        if (!"RESIDENT".equals(payment.getRecordedBy().getRole())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Chỉ có thể từ chối khoản do cư dân gửi");
        }
        if ("VOID".equals(payment.getStatus())) {
            return toResponse(payment);
        }
        if (!"PENDING".equals(payment.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Chỉ có thể từ chối khoản đang chờ xác nhận");
        }
        payment.setStatus("VOID");
        return toResponse(paymentRepository.save(payment));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public PaymentResponse voidAdminPayment(Long paymentId) {
        Payment payment = lockPayment(paymentId);
        if (!"ADMIN".equals(payment.getRecordedBy().getRole())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Chỉ có thể hủy khoản do Ban quản trị ghi nhận");
        }
        if ("VOID".equals(payment.getStatus())) {
            return toResponse(payment);
        }
        if (payment.getCharge().getCampaign().getStatus() == CampaignStatus.DRAFT
                || !RESERVED_STATUSES.contains(payment.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Khoản thu này không thể hủy");
        }

        payment.voidAdminEntry();
        return toResponse(paymentRepository.save(payment));
    }

    private Payment lockPayment(Long paymentId) {
        long campaignId = paymentRepository.findCampaignId(paymentId).orElseThrow(PaymentService::paymentNotFound);
        // Keep the campaign locked before reading or changing a receipt, as in both recording flows.
        feeCampaignRepository.findByIdForUpdate(campaignId).orElseThrow(PaymentService::paymentNotFound);
        return paymentRepository.findByIdForUpdate(paymentId).orElseThrow(PaymentService::paymentNotFound);
    }

    private static ResponseStatusException paymentNotFound() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, "Không tìm thấy lần nộp tiền");
    }

    private PaymentResponse toResponse(Payment payment) {
        ApartmentCharge charge = payment.getCharge();
        PaymentResponse res = new PaymentResponse();
        res.setId(payment.getId());
        res.setChargeId(charge.getId());
        res.setCampaignId(charge.getCampaign().getId());
        res.setApartmentId(charge.getApartment().getId());
        res.setApartmentCode(charge.getApartment().getApartmentCode());
        res.setReceiptNo(payment.getReceiptNo());
        res.setAmount(payment.getAmount());
        res.setPaidAt(payment.getPaidAt());
        res.setMethod(payment.getMethod());
        res.setStatus(payment.getStatus());
        res.setTransactionRef(payment.getOriginalTransactionRef());
        return res;
    }
}

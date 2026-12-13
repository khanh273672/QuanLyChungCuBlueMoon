package com.BlueMoon.backend.service;

import com.BlueMoon.backend.dto.CreatePaymentRequest;
import com.BlueMoon.backend.dto.PaymentResponse;
import com.BlueMoon.backend.model.Apartment;
import com.BlueMoon.backend.model.ApartmentCharge;
import com.BlueMoon.backend.model.FeeCampaign;
import com.BlueMoon.backend.model.Payment;
import com.BlueMoon.backend.model.User;
import com.BlueMoon.backend.repository.ApartmentChargeRepository;
import com.BlueMoon.backend.repository.ApartmentRepository;
import com.BlueMoon.backend.repository.FeeCampaignRepository;
import com.BlueMoon.backend.repository.PaymentRepository;
import com.BlueMoon.backend.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class PaymentService {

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

    @Transactional
    public PaymentResponse recordPayment(CreatePaymentRequest request) {
        if (request.getAmount() == null || request.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Số tiền nộp phải lớn hơn 0");
        }
        if (request.getReceiptNo() == null || request.getReceiptNo().isBlank()) {
            throw new IllegalArgumentException("Mã biên nhận không được để trống");
        }
        if (request.getMethod() == null || request.getMethod().isBlank()) {
            throw new IllegalArgumentException("Phương thức thanh toán không được để trống");
        }

        Optional<Payment> existingPayment = paymentRepository.findByReceiptNo(request.getReceiptNo().trim());
        if (existingPayment.isPresent()) {
            return toResponse(existingPayment.get());
        }

        FeeCampaign campaign = feeCampaignRepository.findById(request.getCampaignId())
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đợt thu"));

        Apartment apartment = apartmentRepository.findById(request.getApartmentId())
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy căn hộ"));

        User recorder = userRepository.findById(request.getRecordedById())
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy người ghi nhận"));

        ApartmentCharge charge = apartmentChargeRepository
                .findByCampaignIdAndApartmentId(campaign.getId(), apartment.getId())
                .orElseGet(() -> {
                    boolean isContribution = Boolean.FALSE.equals(campaign.getFeeType().getIsMandatory())
                            || "CONTRIBUTION".equalsIgnoreCase(campaign.getFeeType().getCategory());
                    if (!isContribution) {
                        throw new IllegalArgumentException("Căn hộ chưa được phân bổ khoản phí bắt buộc cho đợt này");
                    }
                    ApartmentCharge newCharge = new ApartmentCharge();
                    newCharge.setCampaign(campaign);
                    newCharge.setApartment(apartment);
                    newCharge.setAmountDue(null);
                    return apartmentChargeRepository.save(newCharge);
                });

        Payment payment = new Payment();
        payment.setCharge(charge);
        payment.setRecordedBy(recorder);
        payment.setReceiptNo(request.getReceiptNo().trim());
        payment.setAmount(request.getAmount());
        payment.setPaidAt(null);
        payment.setMethod(request.getMethod().trim());
        payment.setStatus("PENDING");
        payment.setTransactionRef(
                (request.getTransactionRef() == null || request.getTransactionRef().isBlank())
                        ? null
                        : request.getTransactionRef().trim()
        );

        Payment saved = paymentRepository.save(payment);
        return toResponse(saved);
    }

    @Transactional
    public PaymentResponse confirmPayment(Long paymentId) {
        Payment payment = paymentRepository.findByIdForUpdate(paymentId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy lần nộp tiền"));

        if ("CONFIRMED".equalsIgnoreCase(payment.getStatus())) {
            return toResponse(payment);
        }
        if (!"PENDING".equalsIgnoreCase(payment.getStatus())) {
            throw new IllegalArgumentException("Chỉ có thể xác nhận khoản thu đang chờ xác nhận.");
        }

        payment.setStatus("CONFIRMED");
        if (payment.getPaidAt() == null) {
            payment.setPaidAt(LocalDateTime.now());
        }
        return toResponse(paymentRepository.save(payment));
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
        res.setTransactionRef(payment.getTransactionRef());
        return res;
    }
}

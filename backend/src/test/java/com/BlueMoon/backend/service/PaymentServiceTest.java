package com.BlueMoon.backend.service;

import com.BlueMoon.backend.dto.CreatePaymentRequest;
import com.BlueMoon.backend.model.Apartment;
import com.BlueMoon.backend.model.ApartmentCharge;
import com.BlueMoon.backend.model.CampaignStatus;
import com.BlueMoon.backend.model.FeeCampaign;
import com.BlueMoon.backend.model.Payment;
import com.BlueMoon.backend.model.User;
import com.BlueMoon.backend.repository.ApartmentChargeRepository;
import com.BlueMoon.backend.repository.ApartmentRepository;
import com.BlueMoon.backend.repository.FeeCampaignRepository;
import com.BlueMoon.backend.repository.PaymentRepository;
import com.BlueMoon.backend.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {
    @Mock private PaymentRepository payments;
    @Mock private ApartmentChargeRepository charges;
    @Mock private FeeCampaignRepository campaigns;
    @Mock private ApartmentRepository apartments;
    @Mock private UserRepository users;
    @InjectMocks private PaymentService service;

    private final FeeCampaign campaign = new FeeCampaign();
    private final CreatePaymentRequest request = new CreatePaymentRequest();
    private final Apartment apartment = new Apartment();
    private final ApartmentCharge charge = new ApartmentCharge();
    private final Payment payment = new Payment();
    private final User recorder = new User();

    @BeforeEach
    void setUp() {
        campaign.setId(1L);
        campaign.setStatus(CampaignStatus.CLOSED);
        apartment.setId(2L);
        charge.setId(4L);
        charge.setCampaign(campaign);
        charge.setApartment(apartment);

        payment.setId(3L);
        payment.setCharge(charge);
        payment.setRecordedBy(recorder);
        recorder.setRole("RESIDENT");
        payment.setAmount(new BigDecimal("15000"));
        payment.setMethod("TRANSFER");
        payment.setStatus("CONFIRMED");
        payment.setTransactionRef("BANK-001");

        request.setCampaignId(1L);
        request.setApartmentId(2L);
        request.setReceiptNo(" RC-001 ");
        request.setAmount(new BigDecimal("15000.00"));
        request.setMethod(" transfer ");
        request.setTransactionRef(" BANK-001 ");
    }

    @Test
    void sameReceiptAndDataReturnsOriginalPaymentEvenAfterCampaignCloses() {
        when(campaigns.findByIdForUpdate(1L)).thenReturn(Optional.of(campaign));
        when(payments.existsByTransactionRef("BANK-001")).thenReturn(true);
        when(payments.findByReceiptNo("RC-001")).thenReturn(Optional.of(payment));

        var response = service.recordPayment(request, "admin");

        assertEquals(3L, response.getId());
        assertEquals("CONFIRMED", response.getStatus());
        verify(payments, never()).save(any());
    }

    @Test
    void newReceiptWithAnActiveTransactionReferenceIsRejected() {
        campaign.setStatus(CampaignStatus.OPEN);
        when(campaigns.findByIdForUpdate(1L)).thenReturn(Optional.of(campaign));
        when(payments.existsByTransactionRef("BANK-001")).thenReturn(true);

        var error = assertThrows(ResponseStatusException.class, () -> service.recordPayment(request, "admin"));

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        assertEquals("Mã giao dịch đã được sử dụng", error.getReason());
        verify(payments, never()).save(any());
    }

    @ParameterizedTest(name = "Receipt conflict when {0} changes")
    @MethodSource("differences")
    void sameReceiptWithDifferentDataIsRejected(String field, Consumer<CreatePaymentRequest> change) {
        change.accept(request);
        when(campaigns.findByIdForUpdate(request.getCampaignId())).thenReturn(Optional.of(campaign));
        when(payments.findByReceiptNo("RC-001")).thenReturn(Optional.of(payment));

        var error = assertThrows(ResponseStatusException.class, () -> service.recordPayment(request, "admin"));

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        verify(payments, never()).save(any());
    }

    @Test
    void manualMandatoryPaymentCannotExceedBalanceReservedByOtherPayments() {
        campaign.setStatus(CampaignStatus.OPEN);
        charge.setAmountDue(new BigDecimal("95000"));
        request.setAmount(new BigDecimal("40000"));
        when(campaigns.findByIdForUpdate(1L)).thenReturn(Optional.of(campaign));
        when(apartments.findById(2L)).thenReturn(Optional.of(apartment));
        when(users.findByUsername("admin")).thenReturn(Optional.of(recorder));
        when(charges.findByCampaignIdAndApartmentId(1L, 2L)).thenReturn(Optional.of(charge));
        when(payments.sumForCharge(4L, List.of("PENDING", "CONFIRMED"))).thenReturn(new BigDecimal("60000"));

        var error = assertThrows(ResponseStatusException.class, () -> service.recordPayment(request, "admin"));

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        verify(payments, never()).save(any());
    }

    @Test
    void confirmingAnExistingPendingPaymentCannotExceedAmountDue() {
        charge.setAmountDue(new BigDecimal("95000"));
        payment.setStatus("PENDING");
        stubPaymentLock();
        when(payments.sumForCharge(4L, List.of("CONFIRMED"))).thenReturn(new BigDecimal("85000"));

        var error = assertThrows(ResponseStatusException.class, () -> service.confirmPayment(3L));

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        assertEquals("PENDING", payment.getStatus());
        verify(payments, never()).save(any());
    }

    @Test
    void rejectingAPendingResidentPaymentIsIdempotentAndPreventsConfirmation() {
        payment.setStatus("PENDING");
        stubPaymentLock();
        when(payments.save(payment)).thenReturn(payment);

        assertEquals("VOID", service.rejectResidentPayment(3L).getStatus());
        assertEquals("VOID", service.rejectResidentPayment(3L).getStatus());
        assertEquals("BANK-001", payment.getTransactionRef());
        assertThrows(IllegalArgumentException.class, () -> service.confirmPayment(3L));
        verify(payments).save(payment);
    }

    @Test
    void confirmedResidentPaymentCannotBeRejected() {
        stubPaymentLock();

        var error = assertThrows(ResponseStatusException.class, () -> service.rejectResidentPayment(3L));

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        assertEquals("CONFIRMED", payment.getStatus());
        verify(payments, never()).save(any());
    }

    @ParameterizedTest
    @ValueSource(strings = {"PENDING", "CONFIRMED"})
    void voidingAdminPaymentKeepsHistoryAndReleasesTransactionReference(String status) {
        recorder.setRole("ADMIN");
        payment.setStatus(status);
        LocalDateTime paidAt = "CONFIRMED".equals(status) ? LocalDateTime.of(2026, 12, 13, 9, 0) : null;
        payment.setPaidAt(paidAt);
        stubPaymentLock();
        when(payments.save(payment)).thenReturn(payment);
        when(payments.findByReceiptNo("RC-001")).thenReturn(Optional.of(payment));

        var result = service.voidAdminPayment(3L);
        assertEquals("VOID", result.getStatus());
        assertEquals("BANK-001", result.getTransactionRef());
        assertEquals(paidAt, result.getPaidAt());
        assertNull(payment.getTransactionRef());
        assertEquals("VOID", service.voidAdminPayment(3L).getStatus());
        when(payments.existsByTransactionRef("BANK-001")).thenReturn(true);
        assertEquals("VOID", service.findRecordedPayment(request).orElseThrow().getStatus());
        assertThrows(IllegalArgumentException.class, () -> service.confirmPayment(3L));
        verify(payments).save(payment);
    }

    @Test
    void voidingAdminPaymentDoesNotApplyToResidentReceipts() {
        payment.setStatus("PENDING");
        stubPaymentLock();

        var error = assertThrows(ResponseStatusException.class, () -> service.voidAdminPayment(3L));

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        assertEquals("PENDING", payment.getStatus());
        verify(payments, never()).save(any());
    }

    private void stubPaymentLock() {
        when(payments.findCampaignId(3L)).thenReturn(Optional.of(1L));
        when(campaigns.findByIdForUpdate(1L)).thenReturn(Optional.of(campaign));
        when(payments.findByIdForUpdate(3L)).thenReturn(Optional.of(payment));
    }

    private static Stream<Arguments> differences() {
        return Stream.of(
                Arguments.of("campaign", (Consumer<CreatePaymentRequest>) r -> r.setCampaignId(4L)),
                Arguments.of("apartment", (Consumer<CreatePaymentRequest>) r -> r.setApartmentId(5L)),
                Arguments.of("amount", (Consumer<CreatePaymentRequest>) r -> r.setAmount(new BigDecimal("27000"))),
                Arguments.of("method", (Consumer<CreatePaymentRequest>) r -> r.setMethod("CASH")),
                Arguments.of("transaction reference", (Consumer<CreatePaymentRequest>) r -> r.setTransactionRef("BANK-002")));
    }
}

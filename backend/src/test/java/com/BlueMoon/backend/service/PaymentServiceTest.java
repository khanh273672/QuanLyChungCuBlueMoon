package com.BlueMoon.backend.service;

import com.BlueMoon.backend.dto.CreatePaymentRequest;
import com.BlueMoon.backend.model.Apartment;
import com.BlueMoon.backend.model.ApartmentCharge;
import com.BlueMoon.backend.model.CampaignStatus;
import com.BlueMoon.backend.model.FeeCampaign;
import com.BlueMoon.backend.model.Payment;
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
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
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

    @BeforeEach
    void setUp() {
        campaign.setId(1L);
        campaign.setStatus(CampaignStatus.CLOSED);
        Apartment apartment = new Apartment();
        apartment.setId(2L);
        ApartmentCharge charge = new ApartmentCharge();
        charge.setCampaign(campaign);
        charge.setApartment(apartment);

        Payment payment = new Payment();
        payment.setId(3L);
        payment.setCharge(charge);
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
        when(payments.findByReceiptNo("RC-001")).thenReturn(Optional.of(payment));
    }

    @Test
    void sameReceiptAndDataReturnsOriginalPaymentEvenAfterCampaignCloses() {
        when(campaigns.findByIdForUpdate(1L)).thenReturn(Optional.of(campaign));

        var response = service.recordPayment(request, "admin");

        assertEquals(3L, response.getId());
        assertEquals("CONFIRMED", response.getStatus());
        verify(payments, never()).save(any());
    }

    @ParameterizedTest(name = "Receipt conflict when {0} changes")
    @MethodSource("differences")
    void sameReceiptWithDifferentDataIsRejected(String field, Consumer<CreatePaymentRequest> change) {
        change.accept(request);
        when(campaigns.findByIdForUpdate(request.getCampaignId())).thenReturn(Optional.of(campaign));

        var error = assertThrows(ResponseStatusException.class, () -> service.recordPayment(request, "admin"));

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        verify(payments, never()).save(any());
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

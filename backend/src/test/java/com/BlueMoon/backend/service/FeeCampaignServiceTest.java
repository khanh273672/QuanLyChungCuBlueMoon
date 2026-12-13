package com.BlueMoon.backend.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import com.BlueMoon.backend.dto.CampaignRequest;
import com.BlueMoon.backend.dto.CampaignResponse;
import com.BlueMoon.backend.dto.CampaignUpdateRequest;
import com.BlueMoon.backend.model.*;
import org.springframework.web.server.ResponseStatusException;
import com.BlueMoon.backend.repository.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FeeCampaignServiceTest {
    @Mock FeeCampaignRepository campaignRepo;
    @Mock FeeTypeRepository typeRepo;
    @Mock ApartmentRepository apartmentRepo;
    @Mock ApartmentChargeRepository chargeRepo;
    @Mock UserRepository userRepo;
    @InjectMocks FeeCampaignService service;

    FeeType mandatory, voluntary;
    User admin = new User();

    @BeforeEach
    void setUp() {
        mandatory = new FeeType();
        ReflectionTestUtils.setField(mandatory, "id", 1L);
        mandatory.setName("Phí quản lý");
        mandatory.setCategory(FeeCategory.MANAGEMENT);
        mandatory.setIsMandatory(true);

        voluntary = new FeeType();
        ReflectionTestUtils.setField(voluntary, "id", 2L);
        voluntary.setName("Quỹ vì người nghèo");
        voluntary.setCategory(FeeCategory.CONTRIBUTION);
        voluntary.setIsMandatory(false);

        ReflectionTestUtils.setField(admin, "id", 9L);
        lenient().when(userRepo.findByUsername("admin")).thenReturn(Optional.of(admin));
        lenient().when(campaignRepo.save(any(FeeCampaign.class))).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void mandatoryCampaignCreatesChargePerApartment() {
        when(typeRepo.findByIdForUpdate(1L)).thenReturn(Optional.of(mandatory));
        when(apartmentRepo.findAll()).thenReturn(List.of(new Apartment(), new Apartment(), new Apartment()));

        CampaignResponse res = service.create(new CampaignRequest(
                1L, "Phí quản lý T12", LocalDate.of(2026, 12, 1), null,
                LocalDate.of(2026, 12, 31), new BigDecimal("150000"), null), "admin");

        assertEquals(3, res.chargeCount());
        verify(chargeRepo).saveAll(argThat(list -> {
            int n = 0;
            for (Object o : (Iterable<?>) list) {
                n++;
                assertEquals(new BigDecimal("150000"), ((ApartmentCharge) o).getAmountDue());
            }
            return n == 3;
        }));
    }

    @Test
    void voluntaryCampaignCreatesNoCharges() {
        when(typeRepo.findByIdForUpdate(2L)).thenReturn(Optional.of(voluntary));

        CampaignResponse res = service.create(new CampaignRequest(
                2L, "Quỹ vì người nghèo 2026", LocalDate.of(2026, 12, 1), null, null, null, null), "admin");

        assertEquals(0, res.chargeCount());
        verify(chargeRepo).saveAll(argThat(list -> !((Iterable<?>) list).iterator().hasNext()));
    }

    @Test
    void voluntaryCampaignRejectsAmountDue() {
        when(typeRepo.findByIdForUpdate(2L)).thenReturn(Optional.of(voluntary));
        assertThrows(ResponseStatusException.class, () -> service.create(new CampaignRequest(
                2L, "X", LocalDate.of(2026, 12, 1), null, null, new BigDecimal("1000"), null), "admin"));
    }

    @Test
    void rejectsEndDateBeforeStartDate() {
        when(typeRepo.findByIdForUpdate(1L)).thenReturn(Optional.of(mandatory));
        assertThrows(ResponseStatusException.class, () -> service.create(new CampaignRequest(
                1L, "X", LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 1),
                null, new BigDecimal("1000"), null), "admin"));
    }

    private static Apartment apt(String code, String area) {
        Apartment a = new Apartment();
        ReflectionTestUtils.setField(a, "apartmentCode", code);
        if (area != null) ReflectionTestUtils.setField(a, "area", new BigDecimal(area));
        return a;
    }

    private FeeCampaign openCampaign() {
        FeeCampaign c = new FeeCampaign();
        ReflectionTestUtils.setField(c, "id", 5L);
        c.setFeeType(mandatory);
        c.setCreatedBy(admin);
        c.setStatus(CampaignStatus.OPEN);
        return c;
    }

    @Test
    void perM2ChargeIsUnitPriceTimesArea() {
        mandatory.setPricingMethod(PricingMethod.PER_M2);
        mandatory.setUnitPrice(new BigDecimal("10000"));
        when(typeRepo.findByIdForUpdate(1L)).thenReturn(Optional.of(mandatory));
        when(apartmentRepo.findAll()).thenReturn(List.of(apt("A101", "50"), apt("A102", "65.5")));

        service.create(new CampaignRequest(1L, "Phí quản lý T12", LocalDate.of(2026, 12, 1),
                null, null, null, null), "admin");

        verify(chargeRepo).saveAll(argThat(list -> {
            List<BigDecimal> amounts = new java.util.ArrayList<>();
            for (Object o : (Iterable<?>) list) amounts.add(((ApartmentCharge) o).getAmountDue());
            return amounts.equals(List.of(new BigDecimal("500000"), new BigDecimal("655000")));
        }));
    }

    @Test
    void perM2RejectsApartmentWithoutArea() {
        mandatory.setPricingMethod(PricingMethod.PER_M2);
        mandatory.setUnitPrice(new BigDecimal("10000"));
        when(typeRepo.findByIdForUpdate(1L)).thenReturn(Optional.of(mandatory));
        when(apartmentRepo.findAll()).thenReturn(List.of(apt("A101", "50"), apt("A999", null)));

        assertThrows(ResponseStatusException.class, () -> service.create(new CampaignRequest(
                1L, "X", LocalDate.of(2026, 12, 1), null, null, null, null), "admin"));
        verify(campaignRepo, never()).save(any());
    }

    @Test
    void updatingCampaignDatesLeavesChargeDeadlinesUnlessRequested() {
        FeeCampaign c = openCampaign();
        when(campaignRepo.findByIdForUpdate(5L)).thenReturn(Optional.of(c));
        LocalDate start = LocalDate.of(2026, 12, 8);
        LocalDate end = LocalDate.of(2026, 12, 28);

        CampaignResponse updated = service.update(5L, new CampaignUpdateRequest(" Phí quản lý tháng 12 ", start, end, null));

        assertEquals("Phí quản lý tháng 12", updated.name());
        assertEquals(start, updated.startDate());
        assertEquals(end, updated.endDate());
        assertEquals(CampaignStatus.OPEN, updated.status());
        verify(chargeRepo, never()).updateDueDate(any(), any());
    }

    @Test
    void updatingAndClearingChargeDeadlinesAreExplicit() {
        FeeCampaign c = openCampaign();
        when(campaignRepo.findByIdForUpdate(5L)).thenReturn(Optional.of(c));
        LocalDate start = LocalDate.of(2026, 12, 8);
        LocalDate due = LocalDate.of(2026, 12, 26);

        service.update(5L, new CampaignUpdateRequest("Phí quản lý", start, null, new CampaignUpdateRequest.DueDateUpdate(due)));
        service.update(5L, new CampaignUpdateRequest("Phí quản lý", start, null, new CampaignUpdateRequest.DueDateUpdate(null)));

        verify(chargeRepo).updateDueDate(5L, due);
        verify(chargeRepo).updateDueDate(5L, null);
    }

    @Test
    void closedCampaignCannotBeEdited() {
        FeeCampaign c = openCampaign();
        c.setStatus(CampaignStatus.CLOSED);
        c.setName("Tên đã lưu");
        when(campaignRepo.findByIdForUpdate(5L)).thenReturn(Optional.of(c));

        assertThrows(ResponseStatusException.class, () -> service.update(5L,
                new CampaignUpdateRequest("Tên mới", LocalDate.of(2026, 12, 8), null, null)));
        assertEquals("Tên đã lưu", c.getName());
        verifyNoInteractions(chargeRepo);
    }

    @Test
    void invalidCampaignPeriodIsRejectedBeforeEditing() {
        FeeCampaign c = openCampaign();
        c.setName("Tên đã lưu");
        when(campaignRepo.findByIdForUpdate(5L)).thenReturn(Optional.of(c));

        assertThrows(ResponseStatusException.class, () -> service.update(5L,
                new CampaignUpdateRequest("Tên mới", LocalDate.of(2026, 12, 8), LocalDate.of(2026, 12, 7), null)));
        assertEquals("Tên đã lưu", c.getName());
        verifyNoInteractions(chargeRepo);
    }

    @Test
    void closeOpenCampaign() {
        FeeCampaign c = openCampaign();
        when(campaignRepo.findByIdForUpdate(5L)).thenReturn(Optional.of(c));

        service.changeStatus(5L, CampaignStatus.CLOSED);
        assertEquals(CampaignStatus.CLOSED, c.getStatus());
    }

    @Test
    void closedCampaignCannotChangeStatusAgain() {
        FeeCampaign c = openCampaign();
        c.setStatus(CampaignStatus.CLOSED);
        when(campaignRepo.findByIdForUpdate(5L)).thenReturn(Optional.of(c));

        assertThrows(ResponseStatusException.class, () -> service.changeStatus(5L, CampaignStatus.OPEN));
    }

    @Test
    void draftCampaignCannotBeClosed() {
        FeeCampaign c = openCampaign();
        c.setStatus(CampaignStatus.DRAFT);
        when(campaignRepo.findByIdForUpdate(5L)).thenReturn(Optional.of(c));

        assertThrows(ResponseStatusException.class, () -> service.changeStatus(5L, CampaignStatus.CLOSED));
    }

    @Test
    void openCampaignCannotGoBackToDraft() {
        FeeCampaign c = openCampaign();
        when(campaignRepo.findByIdForUpdate(5L)).thenReturn(Optional.of(c));

        assertThrows(ResponseStatusException.class, () -> service.changeStatus(5L, CampaignStatus.DRAFT));
        assertEquals(CampaignStatus.OPEN, c.getStatus());
    }
}

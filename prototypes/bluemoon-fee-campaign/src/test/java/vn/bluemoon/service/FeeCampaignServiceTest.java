package vn.bluemoon.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import vn.bluemoon.dto.CampaignRequest;
import vn.bluemoon.dto.CampaignResponse;
import vn.bluemoon.entity.*;
import vn.bluemoon.exception.BadRequestException;
import vn.bluemoon.repository.*;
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
    @Mock UserRepository userRepo;
    @Mock ApartmentRepository apartmentRepo;
    @Mock ApartmentChargeRepository chargeRepo;
    @InjectMocks FeeCampaignService service;

    FeeType mandatory, voluntary;
    User admin = new User();

    @BeforeEach
    void setUp() {
        mandatory = new FeeType();
        ReflectionTestUtils.setField(mandatory, "id", 1L);
        mandatory.setName("Phí quản lý");
        mandatory.setCategory(FeeCategory.MANAGEMENT);
        mandatory.setMandatory(true);

        voluntary = new FeeType();
        ReflectionTestUtils.setField(voluntary, "id", 2L);
        voluntary.setName("Quỹ vì người nghèo");
        voluntary.setCategory(FeeCategory.CONTRIBUTION);
        voluntary.setMandatory(false);

        ReflectionTestUtils.setField(admin, "id", 9L);
        lenient().when(userRepo.findById(9L)).thenReturn(Optional.of(admin));
        lenient().when(campaignRepo.save(any(FeeCampaign.class))).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void mandatoryCampaignCreatesChargePerApartment() {
        when(typeRepo.findById(1L)).thenReturn(Optional.of(mandatory));
        when(apartmentRepo.findAll()).thenReturn(List.of(new Apartment(), new Apartment(), new Apartment()));

        CampaignResponse res = service.create(new CampaignRequest(
                1L, 9L, "Phí quản lý T12", LocalDate.of(2026, 12, 1), null,
                LocalDate.of(2026, 12, 31), new BigDecimal("150000"), null));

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
        when(typeRepo.findById(2L)).thenReturn(Optional.of(voluntary));

        CampaignResponse res = service.create(new CampaignRequest(
                2L, 9L, "Quỹ vì người nghèo 2026", LocalDate.of(2026, 12, 1), null, null, null, null));

        assertEquals(0, res.chargeCount());
        verify(chargeRepo).saveAll(argThat(list -> !((Iterable<?>) list).iterator().hasNext()));
    }

    @Test
    void voluntaryCampaignRejectsAmountDue() {
        when(typeRepo.findById(2L)).thenReturn(Optional.of(voluntary));
        assertThrows(BadRequestException.class, () -> service.create(new CampaignRequest(
                2L, 9L, "X", LocalDate.of(2026, 12, 1), null, null, new BigDecimal("1000"), null)));
    }

    @Test
    void rejectsEndDateBeforeStartDate() {
        when(typeRepo.findById(1L)).thenReturn(Optional.of(mandatory));
        assertThrows(BadRequestException.class, () -> service.create(new CampaignRequest(
                1L, 9L, "X", LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 1),
                null, new BigDecimal("1000"), null)));
    }
}

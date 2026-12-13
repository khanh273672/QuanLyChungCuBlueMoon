package com.BlueMoon.backend.service;

import com.BlueMoon.backend.dto.FeeTypeRequest;
import com.BlueMoon.backend.model.FeeCategory;
import com.BlueMoon.backend.model.FeeType;
import com.BlueMoon.backend.model.PricingMethod;
import com.BlueMoon.backend.repository.FeeCampaignRepository;
import com.BlueMoon.backend.repository.FeeTypeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FeeTypeServiceTest {
    @Mock private FeeTypeRepository types;
    @Mock private FeeCampaignRepository campaigns;
    @InjectMocks private FeeTypeService service;

    private final FeeType type = new FeeType();

    @BeforeEach
    void setUp() {
        type.setId(1L);
        type.setCategory(FeeCategory.WATER);
        type.setIsMandatory(true);
        when(types.findByIdForUpdate(1L)).thenReturn(Optional.of(type));
    }

    @Test
    void updatesPriceOfTypeUsedByCampaigns() {
        when(campaigns.existsByFeeTypeId(1L)).thenReturn(true);
        var request = new FeeTypeRequest("Tiền nước", FeeCategory.WATER, new BigDecimal("95000.1250"),
                true, PricingMethod.PER_APARTMENT, " Giá kỳ sau ");

        var updated = service.update(1L, request);

        assertEquals(new BigDecimal("95000.1250"), type.getUnitPrice());
        assertEquals("95000.125", updated.unitPriceExact());
        assertEquals("Giá kỳ sau", updated.description());
        assertTrue(updated.usedByCampaigns());
    }

    @Test
    void cannotChangeCategoryOfTypeUsedByCampaigns() {
        when(campaigns.existsByFeeTypeId(1L)).thenReturn(true);
        var request = new FeeTypeRequest("Điện", FeeCategory.ELECTRICITY, null, true, null, null);

        var error = assertThrows(ResponseStatusException.class, () -> service.update(1L, request));

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        assertEquals(FeeCategory.WATER, type.getCategory());
    }

    @Test
    void canChangeCategoryBeforeFirstCampaign() {
        var request = new FeeTypeRequest("Điện", FeeCategory.ELECTRICITY, null, true, null, null);

        var updated = service.update(1L, request);

        assertEquals(FeeCategory.ELECTRICITY, updated.category());
        assertEquals(PricingMethod.PER_APARTMENT, updated.pricingMethod());
    }
}

package com.atelie.ecommerce.application.service.subscription;

import com.atelie.ecommerce.domain.subscription.gateway.SubscriptionPlanGateway;
import com.atelie.ecommerce.domain.subscription.model.SubscriptionPlan;
import com.atelie.ecommerce.domain.media.MediaGateway;
import com.atelie.ecommerce.domain.media.model.MediaAsset;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SubscriptionPlanServiceTest {

    @Mock
    private SubscriptionPlanGateway planGateway;

    @Mock
    private MediaGateway mediaGateway;

    @InjectMocks
    private SubscriptionPlanService planService;

    private static final UUID PLAN_ID = UUID.randomUUID();

    @Test
    @DisplayName("[CF] listAll - Sucesso com inicialização")
    void listAll_Success() {
        SubscriptionPlan plan = createFullPlan();
        when(planGateway.findAll()).thenReturn(List.of(plan));

        List<SubscriptionPlan> result = planService.listAll();

        assertNotNull(result);
        assertFalse(result.isEmpty());
        verify(planGateway).findAll();
    }

    @Test
    @DisplayName("[CF] listActive - Sucesso")
    void listActive_Success() {
        SubscriptionPlan plan = createFullPlan();
        when(planGateway.findActive()).thenReturn(List.of(plan));

        List<SubscriptionPlan> result = planService.listActive();

        assertNotNull(result);
        assertFalse(result.isEmpty());
        verify(planGateway).findActive();
    }

    @Test
    @DisplayName("[CF] getById - Sucesso")
    void getById_Success() {
        SubscriptionPlan plan = createFullPlan();
        when(planGateway.findById(PLAN_ID)).thenReturn(Optional.of(plan));

        SubscriptionPlan result = planService.getById(PLAN_ID);

        assertNotNull(result);
        assertEquals(PLAN_ID, result.getId());
    }

    @Test
    @DisplayName("[FE] getById - Plano não encontrado")
    void getById_NotFound() {
        when(planGateway.findById(PLAN_ID)).thenReturn(Optional.empty());

        assertThrows(com.atelie.ecommerce.domain.exception.NotFoundException.class, 
            () -> planService.getById(PLAN_ID));
    }

    @Test
    @DisplayName("[CF] save - Sem imagem")
    void save_NoImage() {
        SubscriptionPlan domain = SubscriptionPlan.builder()
                .name("Test Plan")
                .type("FIXED")
                .active(true)
                .basePrice(BigDecimal.TEN)
                .build();
        
        when(planGateway.save(any())).thenAnswer(i -> {
            SubscriptionPlan p = i.getArgument(0);
            SubscriptionPlan saved = SubscriptionPlan.builder()
                    .id(UUID.randomUUID())
                    .name(p.getName())
                    .type(p.getType())
                    .active(p.getActive())
                    .basePrice(p.getBasePrice())
                    .build();
            return saved;
        });

        SubscriptionPlan result = planService.save(domain, null);

        assertNotNull(result);
    }

    @Test
    @DisplayName("[CF] delete - Sucesso")
    void delete_Success() {
        doNothing().when(planGateway).deleteById(PLAN_ID);
        
        assertDoesNotThrow(() -> planService.delete(PLAN_ID));
        
        verify(planGateway).deleteById(PLAN_ID);
    }

    private SubscriptionPlan createFullPlan() {
        return SubscriptionPlan.builder()
                .id(PLAN_ID)
                .name("Test Plan")
                .type("FIXED")
                .active(true)
                .basePrice(BigDecimal.valueOf(99.90))
                .build();
    }
}

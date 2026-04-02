package com.atelie.ecommerce.application.service.subscription;

import com.atelie.ecommerce.api.common.exception.NotFoundException;
import com.atelie.ecommerce.domain.subscription.model.SubscriptionPlan;
import com.atelie.ecommerce.infrastructure.persistence.media.MediaAssetEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionFrequencyRuleEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionPlanEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionPlanProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.repository.JpaSubscriptionPlanRepository;
import com.atelie.ecommerce.infrastructure.service.media.MediaStorageService;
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
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SubscriptionPlanServiceTest {

    @Mock
    private JpaSubscriptionPlanRepository planRepository;

    @Mock
    private MediaStorageService mediaStorageService;

    @InjectMocks
    private SubscriptionPlanService planService;

    private static final UUID PLAN_ID = UUID.randomUUID();

    @Test
    @DisplayName("listAll - Sucesso com inicialização")
    void listAll_Success() {
        SubscriptionPlanEntity entity = createFullEntity();
        when(planRepository.findAll()).thenReturn(List.of(entity));

        List<SubscriptionPlan> result = planService.listAll();

        assertNotNull(result);
        assertFalse(result.isEmpty());
        verify(planRepository).findAll();
    }

    @Test
    @DisplayName("listActive - Sucesso")
    void listActive_Success() {
        SubscriptionPlanEntity entity = new SubscriptionPlanEntity();
        entity.setId(UUID.randomUUID());
        entity.setActive(true);
        when(planRepository.findByActiveTrue()).thenReturn(List.of(entity));

        List<SubscriptionPlan> result = planService.listActive();

        assertNotNull(result);
        assertFalse(result.isEmpty());
        verify(planRepository).findByActiveTrue();
    }

    @Test
    @DisplayName("getById - Sucesso")
    void getById_Success() {
        SubscriptionPlanEntity entity = new SubscriptionPlanEntity();
        entity.setId(PLAN_ID);
        when(planRepository.findById(PLAN_ID)).thenReturn(Optional.of(entity));

        SubscriptionPlan result = planService.getById(PLAN_ID);

        assertNotNull(result);
        assertEquals(PLAN_ID, result.getId());
    }

    @Test
    @DisplayName("save - Sucesso com imagem")
    void save_SuccessWithImage() {
        MultipartFile image = mock(MultipartFile.class);
        when(image.isEmpty()).thenReturn(false);
        MediaAssetEntity asset = mock(MediaAssetEntity.class);
        when(asset.getId()).thenReturn(123L);
        when(mediaStorageService.upload(any(), anyString(), anyBoolean())).thenReturn(asset);
        
        SubscriptionPlan domain = SubscriptionPlan.builder()
                .name("Test Plan")
                .type("FIXED")
                .active(true)
                .build();
        
        when(planRepository.save(any())).thenAnswer(i -> {
            SubscriptionPlanEntity e = i.getArgument(0);
            if (e.getId() == null) e.setId(UUID.randomUUID());
            return e;
        });

        SubscriptionPlan result = planService.save(domain, image);

        assertNotNull(result);
        assertTrue(result.getImageUrl().contains("123"));
        verify(planRepository).save(any());
    }

    private SubscriptionPlanEntity createFullEntity() {
        SubscriptionPlanEntity entity = new SubscriptionPlanEntity();
        entity.setId(PLAN_ID);
        entity.setName("Test Plan");
        entity.setType("FIXED");
        entity.setActive(true);
        
        SubscriptionFrequencyRuleEntity rule = new SubscriptionFrequencyRuleEntity();
        rule.setId(UUID.randomUUID());
        rule.setFrequency("MONTHLY");
        rule.setDiscountPercentage(BigDecimal.TEN);
        entity.setFrequencyRules(List.of(rule));
        
        ProductEntity product = new ProductEntity();
        product.setId(UUID.randomUUID());
        product.setName("Test Product");
        
        SubscriptionPlanProductEntity ppe = new SubscriptionPlanProductEntity();
        ppe.setProduct(product);
        ppe.setQuantity(1);
        entity.setProducts(List.of(ppe));
        
        return entity;
    }
}

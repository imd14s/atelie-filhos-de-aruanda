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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Stream;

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

        assertEquals(1, result.size());
        verify(planRepository).findAll();
    }

    @Test
    @DisplayName("listActive - Sucesso")
    void listActive_Success() {
        SubscriptionPlanEntity entity = new SubscriptionPlanEntity();
        when(planRepository.findByActiveTrue()).thenReturn(List.of(entity));

        List<SubscriptionPlan> result = planService.listActive();

        assertEquals(1, result.size());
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
        verify(planRepository).findById(PLAN_ID);
    }

    @Test
    @DisplayName("getById - Não Encontrado")
    void getById_NotFound_ThrowsException() {
        when(planRepository.findById(PLAN_ID)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> planService.getById(PLAN_ID));
    }

    @Test
    @DisplayName("delete - Sucesso")
    void delete_Success() {
        planService.delete(PLAN_ID);
        verify(planRepository).deleteById(PLAN_ID);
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
                .build();
        
        when(planRepository.save(any())).thenAnswer(i -> i.getArgument(0));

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

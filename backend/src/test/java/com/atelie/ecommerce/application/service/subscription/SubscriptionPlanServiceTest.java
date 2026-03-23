package com.atelie.ecommerce.application.service.subscription;

import com.atelie.ecommerce.api.common.exception.NotFoundException;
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
        SubscriptionPlanEntity plan = createFullPlan();
        when(planRepository.findAll()).thenReturn(List.of(plan));

        List<SubscriptionPlanEntity> result = planService.listAll();

        assertEquals(1, result.size());
        verify(planRepository).findAll();
    }

    @Test
    @DisplayName("listActive - Sucesso")
    void listActive_Success() {
        SubscriptionPlanEntity plan = new SubscriptionPlanEntity();
        when(planRepository.findByActiveTrue()).thenReturn(List.of(plan));

        List<SubscriptionPlanEntity> result = planService.listActive();

        assertEquals(1, result.size());
        verify(planRepository).findByActiveTrue();
    }

    @Test
    @DisplayName("getById - Sucesso")
    void getById_Success() {
        SubscriptionPlanEntity plan = new SubscriptionPlanEntity();
        when(planRepository.findById(PLAN_ID)).thenReturn(Optional.of(plan));

        SubscriptionPlanEntity result = planService.getById(PLAN_ID);

        assertNotNull(result);
        verify(planRepository).findById(PLAN_ID);
    }

    @Test
    @DisplayName("getById - Não Encontrado")
    void getById_NotFound_ThrowsException() {
        when(planRepository.findById(PLAN_ID)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> planService.getById(PLAN_ID));
    }

    record SavePlanTestCase(
            String description,
            boolean isNew,
            boolean hasImage,
            boolean imageEmpty,
            boolean uploadError,
            boolean hasFrequencyRules,
            boolean hasProducts,
            boolean hasNullProduct,
            Class<? extends Throwable> expectedException
    ) {}

    @ParameterizedTest(name = "{0}")
    @MethodSource("savePlanScenarios")
    void save_Ddt(SavePlanTestCase testCase) {
        final SubscriptionPlanEntity plan = new SubscriptionPlanEntity();
        if (!testCase.isNew) {
            plan.setId(PLAN_ID);
        }

        final MultipartFile image;
        if (testCase.hasImage) {
            MultipartFile mockedImage = mock(MultipartFile.class);
            lenient().when(mockedImage.isEmpty()).thenReturn(testCase.imageEmpty);
            if (!testCase.imageEmpty) {
                if (testCase.uploadError) {
                    lenient().when(mediaStorageService.upload(any(), anyString(), anyBoolean())).thenThrow(new RuntimeException("Upload failed"));
                } else {
                    MediaAssetEntity asset = mock(MediaAssetEntity.class);
                    lenient().when(asset.getId()).thenReturn(123L);
                    lenient().when(mediaStorageService.upload(any(), anyString(), anyBoolean())).thenReturn(asset);
                }
            }
            image = mockedImage;
        } else {
            image = null;
        }

        if (testCase.hasFrequencyRules) {
            plan.setFrequencyRules(new ArrayList<>(Arrays.asList(new SubscriptionFrequencyRuleEntity(), null)));
        } else if (testCase.description.contains("null")) {
            plan.setFrequencyRules(null);
        }

        if (testCase.hasProducts) {
            List<SubscriptionPlanProductEntity> products = new ArrayList<>();
            
            ProductEntity product = new ProductEntity();
            product.setId(UUID.randomUUID());
            SubscriptionPlanProductEntity planProduct = new SubscriptionPlanProductEntity();
            planProduct.setProduct(product);
            products.add(planProduct);
            
            if (testCase.hasNullProduct) {
                products.add(null);
                products.add(new SubscriptionPlanProductEntity()); // Sem produto
                
                SubscriptionPlanProductEntity pNoId = new SubscriptionPlanProductEntity();
                pNoId.setProduct(new ProductEntity()); // getId() é null
                products.add(pNoId);
            }
            
            plan.setProducts(products);
        } else if (testCase.description.contains("null")) {
            plan.setProducts(null);
        }

        if (testCase.expectedException != null) {
            assertThrows(testCase.expectedException, () -> planService.save(plan, image));
        } else {
            when(planRepository.save(any())).thenAnswer(i -> i.getArgument(0));
            SubscriptionPlanEntity result = planService.save(plan, image);

            assertNotNull(result);
            if (testCase.isNew) assertNotNull(result.getId());
            if (testCase.hasImage && !testCase.imageEmpty) assertTrue(result.getImageUrl().contains("123"));
            if (testCase.hasFrequencyRules) {
                assertEquals(1, result.getFrequencyRules().size());
                assertNotNull(result.getFrequencyRules().get(0).getPlan());
            }
            if (testCase.hasProducts) {
                assertEquals(1, result.getProducts().size());
                assertNotNull(result.getProducts().get(0).getPlan());
                assertNotNull(result.getProducts().get(0).getId());
            }
            verify(planRepository).save(any());
        }
    }

    static Stream<Arguments> savePlanScenarios() {
        return Stream.of(
                Arguments.of(new SavePlanTestCase("Novo com imagem e regras completa", true, true, false, false, true, true, true, null)),
                Arguments.of(new SavePlanTestCase("Existente sem listas (null)", false, false, false, false, false, false, false, null)),
                Arguments.of(new SavePlanTestCase("Com imagem vazia", false, true, true, false, false, false, false, null)),
                Arguments.of(new SavePlanTestCase("Erro upload", true, true, false, true, false, false, false, RuntimeException.class))
        );
    }

    @Test
    @DisplayName("initializePlan - Ramos faltantes")
    void initializePlan_MissingBranches() {
        SubscriptionPlanEntity plan = new SubscriptionPlanEntity();
        plan.setFrequencyRules(null);
        plan.setProducts(new ArrayList<>(List.of(new SubscriptionPlanProductEntity()))); // product é null
        
        when(planRepository.findById(PLAN_ID)).thenReturn(Optional.of(plan));
        
        SubscriptionPlanEntity result = planService.getById(PLAN_ID);
        assertNotNull(result);
    }

    @Test
    @DisplayName("delete - Sucesso")
    void delete_Success() {
        planService.delete(PLAN_ID);
        verify(planRepository).deleteById(PLAN_ID);
    }

    private SubscriptionPlanEntity createFullPlan() {
        SubscriptionPlanEntity plan = new SubscriptionPlanEntity();
        
        SubscriptionFrequencyRuleEntity rule = new SubscriptionFrequencyRuleEntity();
        plan.setFrequencyRules(List.of(rule));
        
        ProductEntity product = new ProductEntity();
        product.setName("Test Product");
        SubscriptionPlanProductEntity ppe = new SubscriptionPlanProductEntity();
        ppe.setProduct(product);
        plan.setProducts(List.of(ppe));
        
        return plan;
    }
}

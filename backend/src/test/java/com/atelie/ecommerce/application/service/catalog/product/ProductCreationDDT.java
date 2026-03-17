package com.atelie.ecommerce.application.service.catalog.product;

import com.atelie.ecommerce.api.config.DynamicConfigService;
import com.atelie.ecommerce.application.integration.MarketplaceIntegrationFactory;
import com.atelie.ecommerce.application.service.ai.GeminiIntegrationService;
import com.atelie.ecommerce.application.service.inventory.InventoryService;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.model.ProductMedia;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.infrastructure.persistence.cart.JpaCartItemRepository;
import com.atelie.ecommerce.infrastructure.persistence.category.CategoryEntity;
import com.atelie.ecommerce.infrastructure.persistence.category.JpaCategoryRepository;
import com.atelie.ecommerce.infrastructure.persistence.integration.repository.JpaMarketplaceIntegrationRepository;
import com.atelie.ecommerce.infrastructure.persistence.order.JpaOrderItemRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductVariantRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.service.jpa.JpaServiceProviderRepository;
import com.atelie.ecommerce.infrastructure.service.media.CloudinaryService;
import com.atelie.ecommerce.api.common.exception.NotFoundException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductCreationDDT {

    @Mock private JpaProductRepository productRepository;
    @Mock private JpaCategoryRepository categoryRepository;
    @Mock private JpaProductVariantRepository variantRepository;
    @Mock private GtinGeneratorService gtinGenerator;
    @Mock private ApplicationEventPublisher eventPublisher;
    @Mock private InventoryService inventoryService;
    @Mock private JpaServiceProviderRepository providerRepository;
    @Mock private DynamicConfigService configService;
    @Mock private MarketplaceIntegrationFactory marketplaceFactory;
    @Mock private JpaMarketplaceIntegrationRepository marketplaceRepository;
    @Mock private GeminiIntegrationService geminiIntegrationService;
    @Mock private CloudinaryService cloudinaryService;
    @Mock private JpaOrderItemRepository orderItemRepository;
    @Mock private JpaCartItemRepository cartItemRepository;

    @InjectMocks
    private ProductService productService;

    record ProductTestScenario(
        String description,
        Product inputDto,
        boolean categoryExists,
        Class<? extends Exception> expectedException,
        int expectedVariantCount,
        java.util.function.Consumer<ProductEntity> assertions
    ) {}

    @ParameterizedTest(name = "{0}")
    @MethodSource("provideScenarios")
    @DisplayName("DDT: Validação de Fluxo de Criação de Produto")
    void testSaveProduct(ProductTestScenario scenario) {
        // Arrange
        if (scenario.inputDto.getCategoryId() != null) {
            if (scenario.categoryExists) {
                CategoryEntity cat = new CategoryEntity();
                cat.setId(scenario.inputDto.getCategoryId());
                when(categoryRepository.findById(scenario.inputDto.getCategoryId())).thenReturn(Optional.of(cat));
            } else {
                when(categoryRepository.findById(scenario.inputDto.getCategoryId())).thenReturn(Optional.empty());
            }
        }

        lenient().when(productRepository.save(any(ProductEntity.class))).thenAnswer(i -> {
            ProductEntity p = i.getArgument(0);
            if (p.getId() == null) p.setId(UUID.randomUUID());
            p.getVariants().forEach(v -> {
               if (v.getId() == null) v.setId(UUID.randomUUID());
            });
            return p;
        });

        lenient().when(gtinGenerator.generateInternalEan13()).thenReturn("1234567890123");
        lenient().when(providerRepository.findByCode(any())).thenReturn(Optional.empty());

        // Act & Assert
        if (scenario.expectedException != null) {
            assertThrows(scenario.expectedException, () -> productService.saveProduct(scenario.inputDto, null));
        } else {
            Product result = productService.saveProduct(scenario.inputDto, null);
            assertNotNull(result);
            
            // Capture for deep validation if assertions are provided
            if (scenario.assertions != null) {
                verify(productRepository).save(argThat(entity -> {
                    scenario.assertions.accept(entity);
                    return true;
                }));
            }
        }
    }

    static Stream<ProductTestScenario> provideScenarios() {
        UUID categoryId = UUID.randomUUID();
        UUID maliciousId = UUID.randomUUID();

        return Stream.of(
            new ProductTestScenario(
                "HAPPY_01: Produto Simples (Geração de Variante Default)",
                Product.builder().name("Simple").price(BigDecimal.TEN).categoryId(categoryId).build(),
                true, null, 1,
                p -> {
                    assertEquals(1, p.getVariants().size());
                    assertTrue(p.getVariants().iterator().next().getIsMain());
                }
            ),
            new ProductTestScenario(
                "HAPPY_03: Variante com Foto e Vídeo (Preservação de Mídia)",
                Product.builder().name("Media").price(BigDecimal.TEN).categoryId(categoryId)
                    .variants(List.of(ProductVariant.builder()
                        .sku("M-01")
                        .media(List.of(
                            ProductMedia.builder().url("v.mp4").type("VIDEO").build(),
                            ProductMedia.builder().url("i.jpg").type("IMAGE").build()
                        )).build()))
                    .build(),
                true, null, 1,
                p -> {
                    var var = p.getVariants().iterator().next();
                    assertEquals(2, var.getMedia().size());
                    assertTrue(var.getMedia().stream().anyMatch(m -> "VIDEO".equals(m.getType())));
                }
            ),
            new ProductTestScenario(
                "EDGE_01: Ignorar ID malicioso do Frontend (Anti-Detached Error)",
                Product.builder().name("NoDetached").price(BigDecimal.TEN).categoryId(categoryId)
                    .variants(List.of(ProductVariant.builder().id(maliciousId).sku("S-01").build()))
                    .build(),
                true, null, 1,
                p -> {
                    var var = p.getVariants().iterator().next();
                    assertNotEquals(maliciousId, var.getId(), "ID do frontend deve ser ignorado para novas entidades");
                }
            ),
            new ProductTestScenario(
                "ERR_01: Categoria Inexistente",
                Product.builder().name("Fail").price(BigDecimal.TEN).categoryId(UUID.randomUUID()).build(),
                false, NotFoundException.class, 0, null
            )
        );
    }
}

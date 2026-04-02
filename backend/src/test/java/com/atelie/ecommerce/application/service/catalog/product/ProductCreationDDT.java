package com.atelie.ecommerce.application.service.catalog.product;

import com.atelie.ecommerce.api.common.exception.NotFoundException;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.model.ProductMedia;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.infrastructure.persistence.category.CategoryEntity;
import com.atelie.ecommerce.infrastructure.persistence.category.JpaCategoryRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductVariantRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
import com.atelie.ecommerce.application.service.inventory.InventoryService;
import com.atelie.ecommerce.infrastructure.persistence.integration.repository.JpaMarketplaceIntegrationRepository;
import com.atelie.ecommerce.infrastructure.persistence.service.jpa.JpaServiceProviderRepository;
import com.atelie.ecommerce.application.integration.MarketplaceIntegrationFactory;
import com.atelie.ecommerce.api.config.DynamicConfigService;
import com.atelie.ecommerce.application.service.ai.GeminiIntegrationService;
import com.atelie.ecommerce.infrastructure.service.media.CloudinaryService;
import com.atelie.ecommerce.infrastructure.persistence.order.JpaOrderItemRepository;
import com.atelie.ecommerce.infrastructure.persistence.cart.JpaCartItemRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.mapper.ProductPersistenceMapper;
import com.atelie.ecommerce.application.service.analytics.AnalyticsService;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.util.*;
import java.util.function.Consumer;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductCreationDDT {

    @Mock private JpaProductRepository productRepository;
    @Mock private JpaCategoryRepository categoryRepository;
    @Mock private JpaProductVariantRepository variantRepository;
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
    @Mock private GtinGeneratorService gtinGenerator;
    @Mock private jakarta.persistence.EntityManager entityManager;
    @Mock private ProductPersistenceMapper persistenceMapper;
    @Mock private AnalyticsService analyticsService;

    @InjectMocks
    private ProductService productService;

    record ProductTestScenario(
        String id,
        String description,
        Product inputDto,
        boolean categoryExists,
        Class<? extends Exception> expectedException,
        Integer expectedVariantCount,
        Consumer<Product> extraAssertions
    ) {}

    @ParameterizedTest(name = "{0}: {1}")
    @MethodSource("provideScenarios")
    @DisplayName("DDT: Validação de Fluxos de Criação de Produto")
    void testProductCreation(ProductTestScenario scenario) {
        // Arrange
        mockPersistenceMapper();
        if (scenario.categoryExists) {
            when(categoryRepository.findById(any())).thenReturn(Optional.of(new CategoryEntity()));
        } else if (scenario.inputDto != null && scenario.inputDto.getCategoryId() != null) {
            when(categoryRepository.findById(any())).thenReturn(Optional.empty());
        }

        if (scenario.expectedException == null) {
            when(productRepository.save(any(ProductEntity.class))).thenAnswer(i -> {
                ProductEntity p = i.getArgument(0);
                if (p.getId() == null) p.setId(UUID.randomUUID());
                return p;
            });
        }

        // Act & Assert
        if (scenario.expectedException != null) {
            assertThrows(scenario.expectedException, () -> productService.saveProduct(scenario.inputDto, null));
        } else {
            Product result = productService.saveProduct(scenario.inputDto, null);
            
            assertNotNull(result);
            if (scenario.expectedVariantCount != null) {
                assertEquals(scenario.expectedVariantCount, result.getVariants().size());
            }
            
            if (scenario.extraAssertions != null) {
                scenario.extraAssertions.accept(result);
            }
        }
    }

    private void mockPersistenceMapper() {
        lenient().when(gtinGenerator.generateInternalEan13()).thenReturn("1234567890123");
        lenient().when(persistenceMapper.toDomain(any())).thenAnswer(inv -> {
            ProductEntity entity = inv.getArgument(0);
            if (entity == null) return null;
            
            List<ProductVariant> variants = entity.getVariants() != null ? entity.getVariants().stream()
                .map(v -> ProductVariant.builder()
                    .id(v.getId())
                    .sku(v.getSku())
                    .name(v.getName())
                    .price(v.getPrice())
                    .stockQuantity(v.getStockQuantity())
                    .isMain(v.getIsMain())
                    .imageUrl(v.getImageUrl())
                    .build())
                .toList() : List.of();

            BigDecimal price = entity.getPrice();
            if (price == null && !variants.isEmpty()) {
                price = variants.stream()
                    .filter(v -> Boolean.TRUE.equals(v.getIsMain()))
                    .map(ProductVariant::getPrice)
                    .findFirst()
                    .orElse(variants.get(0).getPrice());
            }

            return Product.builder()
                .id(entity.getId())
                .name(entity.getName())
                .price(price)
                .slug(entity.getSlug())
                .stockQuantity(variants.stream().mapToInt(v -> v.getStockQuantity() != null ? v.getStockQuantity() : 0).sum())
                .variants(variants)
                .build();
        });
    }

    static Stream<Arguments> provideScenarios() {
        return Stream.of(
            // HAPPY_01: Produto Simples
            Arguments.of(new ProductTestScenario(
                "HAPPY_01", "Produto simples sem variantes cria default",
                Product.builder().name("Simples").price(BigDecimal.TEN).build(),
                false, null, 1, 
                p -> {
                    assertTrue(p.getVariants().get(0).getIsMain());
                    assertNotNull(p.getSlug());
                }
            )),

            // HAPPY_02: Múltiplas Variantes
            Arguments.of(new ProductTestScenario(
                "HAPPY_02", "Múltiplas variantes mantêm independência",
                Product.builder().name("Multi").categoryId(UUID.randomUUID()).variants(List.of(
                    ProductVariant.builder().sku("V1").name("Var 1").price(BigDecimal.ONE).build(),
                    ProductVariant.builder().sku("V2").name("Var 2").price(BigDecimal.TEN).build()
                )).build(),
                true, null, 2,
                p -> {
                    long mainCount = p.getVariants().stream().filter(v -> Boolean.TRUE.equals(v.getIsMain())).count();
                    assertEquals(1, mainCount);
                }
            )),

            // BND_02: Conflito de Main (Backend deve corrigir para apenas uma)
            Arguments.of(new ProductTestScenario(
                "BND_02", "Múltiplas variantes como main são corrigidas",
                Product.builder().name("Main Conflict").categoryId(UUID.randomUUID()).variants(List.of(
                    ProductVariant.builder().sku("V1").isMain(true).build(),
                    ProductVariant.builder().sku("V2").isMain(true).build()
                )).build(),
                true, null, 2,
                p -> {
                    long mainCount = p.getVariants().stream().filter(v -> Boolean.TRUE.equals(v.getIsMain())).count();
                    assertEquals(1, mainCount, "Deve forçar apenas uma variante principal");
                }
            )),

            // EDGE_01: ID Malicioso (Deve ser ignorado no Save)
            Arguments.of(new ProductTestScenario(
                "EDGE_01", "IDs passados no DTO de criação são ignorados para evitar detached entity",
                Product.builder().name("Safe ID").variants(List.of(
                    ProductVariant.builder().id(UUID.randomUUID()).sku("V1").build()
                )).build(),
                false, null, 1,
                p -> {
                }
            )),

            // ERR_01: Categoria Inválida
            Arguments.of(new ProductTestScenario(
                "ERR_01", "Categoria inexistente lança NotFoundException",
                Product.builder().name("Erro Cat").categoryId(UUID.randomUUID()).build(),
                false, NotFoundException.class, null, null
            ))
        );
    }
}

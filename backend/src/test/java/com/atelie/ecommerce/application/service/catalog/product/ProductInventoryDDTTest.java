package com.atelie.ecommerce.application.service.catalog.product;

import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.domain.inventory.MovementType;
import com.atelie.ecommerce.application.service.inventory.InventoryService;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
import com.atelie.ecommerce.api.common.exception.NotFoundException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductInventoryDDTTest {

    @Mock
    private com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository productRepository;
    @Mock
    private com.atelie.ecommerce.infrastructure.persistence.category.JpaCategoryRepository categoryRepository;
    @Mock
    private com.atelie.ecommerce.infrastructure.persistence.product.JpaProductVariantRepository variantRepository;
    @Mock
    private GtinGeneratorService gtinGenerator;
    @Mock
    private com.atelie.ecommerce.infrastructure.persistence.service.jpa.JpaServiceProviderRepository providerRepository;
    @Mock
    private com.atelie.ecommerce.api.config.DynamicConfigService configService;
    @Mock
    private org.springframework.context.ApplicationEventPublisher eventPublisher;
    @Mock
    private com.atelie.ecommerce.application.integration.MarketplaceIntegrationFactory marketplaceFactory;
    @Mock
    private com.atelie.ecommerce.infrastructure.persistence.integration.repository.JpaMarketplaceIntegrationRepository marketplaceRepository;
    @Mock
    private com.atelie.ecommerce.application.service.ai.GeminiIntegrationService geminiIntegrationService;
    @Mock
    private com.atelie.ecommerce.infrastructure.service.media.CloudinaryService cloudinaryService;
    @Mock
    private InventoryService inventoryService;
    @Mock
    private com.atelie.ecommerce.infrastructure.persistence.order.JpaOrderItemRepository orderItemRepository;
    @Mock
    private com.atelie.ecommerce.infrastructure.persistence.cart.JpaCartItemRepository cartItemRepository;
    @Mock
    private jakarta.persistence.EntityManager entityManager;
    @Mock
    private com.atelie.ecommerce.infrastructure.persistence.product.mapper.ProductPersistenceMapper persistenceMapper;

    @InjectMocks
    private ProductService productService;

    /**
     * Matriz de Dados (Java 21 Record) para o DDT.
     * Define o cenário de entrada e a expectativa de chamadas ao InventoryService.
     */
    record InventoryScenario(
        String name,
        UUID productId,
        List<ProductVariant> variantsInPayload,
        List<ProductVariantEntity> existingVariantsInDb,
        int expectedInventoryCalls,
        boolean shouldFail
    ) {}

    static Stream<InventoryScenario> inventoryScenarios() {
        UUID pId = UUID.randomUUID();
        UUID vExistingId = UUID.randomUUID();

        return Stream.of(
            // 1. Atualização de variante existente com mudança de estoque (Sucesso esperado)
            new InventoryScenario(
                "Atualização de estoque em variante existente",
                pId,
                List.of(ProductVariant.builder().id(vExistingId).sku("SKU-1").stockQuantity(20).build()),
                List.of(createVariantEntity(vExistingId, "SKU-1", 10)),
                1,
                false
            ),
            // 2. Adição de nova variante com estoque (Onde o BUG acontece)
            new InventoryScenario(
                "Adição de nova variante com estoque inicial",
                pId,
                List.of(ProductVariant.builder().sku("NEW-SKU").stockQuantity(50).build()),
                new ArrayList<>(), // Nenhuma variante anterior
                1,
                false
            ),
            // 3. Payload sem variantes (Nenhuma chamada ao inventário)
            new InventoryScenario(
                "Sem mudanças no estoque",
                pId,
                new ArrayList<>(),
                new ArrayList<>(),
                0,
                false
            )
        );
    }

    @ParameterizedTest
    @MethodSource("inventoryScenarios")
    @DisplayName("DDT: Validação de Sincronização de Inventário no UpdateProduct")
    void testInventorySync(InventoryScenario scenario) {
        // Arrange
        ProductEntity existingProduct = new ProductEntity();
        existingProduct.setId(scenario.productId());
        existingProduct.setVariants(new ArrayList<>(scenario.existingVariantsInDb()));
        existingProduct.getVariants().forEach(v -> v.setProduct(existingProduct));

        Product updatePayload = Product.builder()
            .name("Updated Product")
            .variants(scenario.variantsInPayload())
            .build();

        when(productRepository.findByIdWithLock(scenario.productId())).thenReturn(Optional.of(existingProduct));
        when(productRepository.save(any(ProductEntity.class))).thenAnswer(i -> i.getArgument(0));

        // Act
        productService.updateProduct(scenario.productId(), updatePayload, null);

        // Assert
        verify(inventoryService, times(scenario.expectedInventoryCalls())).addMovement(
            any(UUID.class), 
            any(MovementType.class), 
            anyInt(), 
            anyString(), 
            eq("ProductService")
        );
    }

    private static ProductVariantEntity createVariantEntity(UUID id, String sku, int stock) {
        ProductVariantEntity ve = new ProductVariantEntity();
        ve.setId(id);
        ve.setSku(sku);
        ve.setStockQuantity(stock);
        return ve;
    }
}

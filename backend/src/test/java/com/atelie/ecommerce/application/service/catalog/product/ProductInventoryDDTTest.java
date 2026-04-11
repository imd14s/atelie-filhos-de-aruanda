package com.atelie.ecommerce.application.service.catalog.product;

import com.atelie.ecommerce.application.service.inventory.InventoryService;
import com.atelie.ecommerce.domain.catalog.gateway.CategoryGateway;
import com.atelie.ecommerce.domain.catalog.gateway.ProductGateway;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.domain.inventory.MovementType;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.mapper.ProductPersistenceMapper;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductVariantRepository;
import com.atelie.ecommerce.infrastructure.persistence.service.jpa.JpaServiceProviderRepository;
import com.atelie.ecommerce.infrastructure.service.media.CloudinaryService;
import com.atelie.ecommerce.application.service.ai.AiContentService;
import com.atelie.ecommerce.domain.common.validation.SecurityValidator;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.util.*;
import java.util.stream.Stream;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductInventoryDDTTest {

    @Mock private ProductGateway productGateway;
    @Mock private CategoryGateway categoryGateway;
    @Mock private JpaServiceProviderRepository providerRepository;
    @Mock private CloudinaryService cloudinaryService;
    @Mock private ApplicationEventPublisher eventPublisher;
    @Mock private InventoryService inventoryService;
    @Mock private ProductPersistenceMapper persistenceMapper;
    @Mock private EntityManager entityManager;
    @Mock private AiContentService aiService;
    @Mock private JpaProductVariantRepository variantRepository;
  @Mock private SecurityValidator securityValidator;

    private ProductService productService;

    @BeforeEach
    void setUp() {
        productService = new ProductService(
            productGateway,
            categoryGateway,
            cloudinaryService,
            eventPublisher,
            inventoryService,
            persistenceMapper,
            entityManager,
            aiService,
            securityValidator,
            variantRepository
        );

        lenient().doNothing().when(securityValidator).validateField(anyString(), anyString(), anyBoolean(), anyBoolean(), anyBoolean());
        lenient().when(securityValidator.sanitizeHtml(anyString())).thenAnswer(inv -> inv.getArgument(0));

        lenient().when(persistenceMapper.toDomain(any())).thenAnswer(inv -> {
            ProductEntity entity = inv.getArgument(0);
            if (entity == null) return null;
            return Product.builder()
                .id(entity.getId())
                .name(entity.getName())
                .variants(entity.getVariants() != null ? entity.getVariants().stream()
                    .map(v -> ProductVariant.builder()
                        .id(v.getId())
                        .sku(v.getSku())
                        .name(v.getName())
                        .stockQuantity(v.getStockQuantity())
                        .build())
                    .toList() : List.of())
                .build();
        });
    }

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
            new InventoryScenario(
                "Atualização de estoque em variante existente",
                pId,
                List.of(ProductVariant.builder().id(vExistingId).sku("SKU-1").stockQuantity(20).build()),
                List.of(createVariantEntity(vExistingId, "SKU-1", 10)),
                1,
                false
            ),
            new InventoryScenario(
                "Adição de nova variante com estoque inicial",
                pId,
                List.of(ProductVariant.builder().sku("NEW-SKU").stockQuantity(50).build()),
                new ArrayList<>(),
                1,
                false
            ),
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
        ProductEntity existingProduct = new ProductEntity();
        existingProduct.setId(scenario.productId());
        existingProduct.setVariants(new ArrayList<>(scenario.existingVariantsInDb()));
        existingProduct.getVariants().forEach(v -> v.setProduct(existingProduct));

        Product updatePayload = Product.builder()
            .name("Updated Product")
            .variants(scenario.variantsInPayload())
            .build();

        when(productGateway.findByIdWithLock(scenario.productId())).thenReturn(Optional.of(existingProduct));
        when(productGateway.save(any(ProductEntity.class))).thenAnswer(i -> i.getArgument(0));

        productService.updateProduct(scenario.productId(), updatePayload, null);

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

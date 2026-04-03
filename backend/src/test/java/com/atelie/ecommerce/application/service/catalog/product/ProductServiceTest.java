package com.atelie.ecommerce.application.service.catalog.product;

import com.atelie.ecommerce.api.common.exception.NotFoundException;
import com.atelie.ecommerce.application.service.inventory.InventoryService;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.domain.catalog.gateway.CategoryGateway;
import com.atelie.ecommerce.domain.catalog.gateway.ProductGateway;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.mapper.ProductPersistenceMapper;
import com.atelie.ecommerce.infrastructure.persistence.service.jpa.JpaServiceProviderRepository;
import com.atelie.ecommerce.infrastructure.service.media.CloudinaryService;
import com.atelie.ecommerce.application.service.ai.AiContentService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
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

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock private ProductGateway productGateway;
    @Mock private CategoryGateway categoryGateway;
    @Mock private JpaServiceProviderRepository providerRepository;
    @Mock private CloudinaryService cloudinaryService;
    @Mock private ApplicationEventPublisher eventPublisher;
    @Mock private InventoryService inventoryService;
    @Mock private ProductPersistenceMapper persistenceMapper;
    @Mock private EntityManager entityManager;
    @Mock private AiContentService aiService;

    @InjectMocks
    private ProductService productService;

    private UUID categoryId;

    @BeforeEach
    void setUp() {
        categoryId = UUID.randomUUID();
        lenient().when(persistenceMapper.toDomain(any())).thenAnswer(inv -> {
            ProductEntity entity = inv.getArgument(0);
            if (entity == null) return null;
            
            return Product.builder()
                .id(entity.getId())
                .name(entity.getName())
                .price(entity.getPrice())
                .stockQuantity(entity.calculateTotalStockQuantity())
                .imageUrl(entity.getImageUrl())
                .variants(entity.getVariants() != null ? entity.getVariants().stream()
                    .map(v -> ProductVariant.builder()
                        .id(v.getId())
                        .sku(v.getSku())
                        .name(v.getName())
                        .price(v.getPrice())
                        .stockQuantity(v.getStockQuantity())
                        .isMain(v.getIsMain())
                        .build())
                    .toList() : List.of())
                .build();
        });
    }

    @Test
    @DisplayName("should find product by id")
    void findById_ExistingProduct_ShouldReturnProduct() {
        UUID productId = UUID.randomUUID();
        ProductEntity entity = new ProductEntity();
        entity.setId(productId);
        entity.setName("Test Product");

        when(productGateway.findById(productId)).thenReturn(Optional.of(Product.builder()
                .id(productId)
                .name("Test Product")
                .build()));

        Product result = productService.findById(productId);

        assertNotNull(result);
        assertEquals(productId, result.getId());
        assertEquals("Test Product", result.getName());
    }

    @Test
    @DisplayName("should throw exception when product not found")
    void findById_NonExistingProduct_ShouldThrowException() {
        UUID productId = UUID.randomUUID();
        when(productGateway.findById(productId)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> productService.findById(productId));
    }

    @Test
    @DisplayName("should handle product with no variants gracefully")
    void findById_ProductWithNoVariants_ShouldHandleGracefully() {
        UUID productId = UUID.randomUUID();
        when(productGateway.findById(productId)).thenReturn(Optional.of(Product.builder()
                .id(productId)
                .name("No Variant Product")
                .variants(List.of())
                .stockQuantity(0)
                .build()));

        Product result = productService.findById(productId);

        assertNotNull(result);
        assertEquals(0, result.getStockQuantity());
    }

    @ParameterizedTest
    @MethodSource("provideProductSaveScenarios")
    @DisplayName("DDT: should validate product saving logic")
    void saveProduct_DDT(String name, UUID catId, List<ProductVariant> variants, boolean expectedValid, String expectedName) {
        if (catId != null) {
            lenient().when(categoryGateway.findById(catId)).thenReturn(Optional.of(com.atelie.ecommerce.domain.catalog.model.Category.builder()
                    .id(catId)
                    .name("Category")
                    .active(true)
                    .build()));
        }

        Product productRequest = Product.builder()
                .name(name)
                .categoryId(catId)
                .variants(variants)
                .build();

        if (expectedValid) {
            when(productGateway.save(any(ProductEntity.class))).thenAnswer(inv -> inv.getArgument(0));
            Product result = productService.saveProduct(productRequest, null);
            assertNotNull(result);
            assertEquals(expectedName, result.getName());
            if (variants != null && !variants.isEmpty()) {
                assertEquals(variants.size(), result.getVariants().size());
                // Test name inheritance for variants
                result.getVariants().forEach(v -> assertEquals(expectedName, v.getName()));
            }
        } else {
            assertThrows(Exception.class, () -> productService.saveProduct(productRequest, null));
        }
    }

    private static java.util.stream.Stream<Arguments> provideProductSaveScenarios() {
        UUID catId = UUID.randomUUID();
        return java.util.stream.Stream.of(
            // Caminho Feliz
            Arguments.of("Produto Válido", catId, List.of(ProductVariant.builder().sku("SKU1").price(BigDecimal.TEN).build()), true, "Produto Válido"),
            // Herança de nome para variante
            Arguments.of("Produto com Variantes Sem Nome", catId, 
                List.of(ProductVariant.builder().sku("SKU2").price(BigDecimal.ONE).build()), true, "Produto com Variantes Sem Nome"),
            // Cenário sem variantes (deve falhar se a regra de negócio exigir, mas aqui testamos o comportamento atual)
            Arguments.of("Produto Sem Variantes", catId, List.of(), true, "Produto Sem Variantes")
        );
    }

    @Test
    @DisplayName("should update parent variant id correctly")
    void updateProduct_ChangingMainVariant_ShouldUpdateParentId() {
        UUID productId = UUID.randomUUID();
        UUID v1Id = UUID.randomUUID();
        UUID v2Id = UUID.randomUUID();

        ProductEntity existingEntity = new ProductEntity();
        existingEntity.setId(productId);
        existingEntity.setParentVariantId(v1Id);
        
        ProductVariantEntity v1 = new ProductVariantEntity();
        v1.setId(v1Id);
        v1.setProduct(existingEntity);
        v1.setIsMain(true);
        
        ProductVariantEntity v2 = new ProductVariantEntity();
        v2.setId(v2Id);
        v2.setProduct(existingEntity);
        v2.setIsMain(false);
        
        existingEntity.setVariants(new ArrayList<>(Arrays.asList(v1, v2)));

        Product details = Product.builder()
                .id(productId)
                .name("Updated Product")
                .parentVariantId(v2Id)
                .variants(List.of(
                    ProductVariant.builder().id(v1Id).sku("V1").price(BigDecimal.ONE).isMain(false).build(),
                    ProductVariant.builder().id(v2Id).sku("V2").price(BigDecimal.TEN).isMain(true).build()
                ))
                .build();

        when(productGateway.findByIdWithLock(productId)).thenReturn(Optional.of(existingEntity));
        when(productGateway.save(any(ProductEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        productService.updateProduct(productId, details, null);

        assertEquals(v2Id, existingEntity.getParentVariantId());
    }
}

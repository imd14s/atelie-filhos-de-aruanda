package com.atelie.ecommerce.application.service.catalog.product;

import com.atelie.ecommerce.api.common.exception.NotFoundException;
import com.atelie.ecommerce.application.service.inventory.InventoryService;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.infrastructure.persistence.category.JpaCategoryRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.mapper.ProductPersistenceMapper;
import com.atelie.ecommerce.infrastructure.persistence.product.repository.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.repository.JpaProductVariantRepository;
import com.atelie.ecommerce.infrastructure.persistence.service.repository.JpaServiceProviderRepository;
import com.atelie.ecommerce.infrastructure.persistence.marketplace.JpaMarketplaceIntegrationRepository;
import com.atelie.ecommerce.infrastructure.service.marketplace.MarketplaceAdapterFactory;
import com.atelie.ecommerce.infrastructure.service.media.CloudinaryService;
import com.atelie.ecommerce.application.service.ai.GeminiIntegrationService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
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

    @Mock private JpaProductRepository productRepository;
    @Mock private JpaProductVariantRepository variantRepository;
    @Mock private JpaCategoryRepository categoryRepository;
    @Mock private JpaServiceProviderRepository providerRepository;
    @Mock private JpaMarketplaceIntegrationRepository marketplaceRepository;
    @Mock private MarketplaceAdapterFactory marketplaceFactory;
    @Mock private CloudinaryService cloudinaryService;
    @Mock private ApplicationEventPublisher eventPublisher;
    @Mock private InventoryService inventoryService;
    @Mock private ProductPersistenceMapper persistenceMapper;
    @Mock private GeminiIntegrationService geminiIntegrationService;
    @Mock private EntityManager entityManager;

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
        entity.setVariants(new LinkedHashSet<>());

        when(productRepository.findById(productId)).thenReturn(Optional.of(entity));

        Product result = productService.findById(productId);

        assertNotNull(result);
        assertEquals(productId, result.getId());
        assertEquals("Test Product", result.getName());
    }

    @Test
    @DisplayName("should throw exception when product not found")
    void findById_NonExistingProduct_ShouldThrowException() {
        UUID productId = UUID.randomUUID();
        when(productRepository.findById(productId)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> productService.findById(productId));
    }

    @Test
    @DisplayName("should handle product with no variants gracefully")
    void findById_ProductWithNoVariants_ShouldHandleGracefully() {
        UUID productId = UUID.randomUUID();
        ProductEntity entity = new ProductEntity();
        entity.setId(productId);
        entity.setName("No Variant Product");
        entity.setVariants(new LinkedHashSet<>());

        when(productRepository.findById(productId)).thenReturn(Optional.of(entity));

        Product result = productService.findById(productId);

        assertNotNull(result);
        assertEquals(0, result.getStockQuantity());
    }

    @Test
    @DisplayName("should save product with variants and inherit name if blank")
    void saveProduct_WithVariants_ShouldInheritNameIfBlank() {
        Product productRequest = Product.builder()
                .name("New Product")
                .categoryId(categoryId)
                .variants(List.of(
                    ProductVariant.builder().sku("SKU-NEW").price(BigDecimal.TEN).build()
                ))
                .build();

        when(productRepository.save(any(ProductEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        Product result = productService.saveProduct(productRequest, null);

        assertNotNull(result);
        assertEquals("New Product", result.getName());
        assertEquals(1, result.getVariants().size());
        assertEquals("New Product", result.getVariants().get(0).getName());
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
        
        existingEntity.setVariants(new LinkedHashSet<>(Arrays.asList(v1, v2)));

        Product details = Product.builder()
                .id(productId)
                .name("Updated Product")
                .parentVariantId(v2Id)
                .variants(List.of(
                    ProductVariant.builder().id(v1Id).sku("V1").price(BigDecimal.ONE).isMain(false).build(),
                    ProductVariant.builder().id(v2Id).sku("V2").price(BigDecimal.TEN).isMain(true).build()
                ))
                .build();

        when(productRepository.findByIdWithLock(productId)).thenReturn(Optional.of(existingEntity));
        when(productRepository.save(any(ProductEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        productService.updateProduct(productId, details, null);

        assertEquals(v2Id, existingEntity.getParentVariantId());
    }
}

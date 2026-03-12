package com.atelie.ecommerce.application.service.catalog.product;

import com.atelie.ecommerce.api.common.exception.NotFoundException;
import com.atelie.ecommerce.domain.catalog.event.ProductSavedEvent;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.infrastructure.persistence.category.CategoryEntity;
import com.atelie.ecommerce.infrastructure.persistence.category.JpaCategoryRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductVariantRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.api.config.DynamicConfigService;
import com.atelie.ecommerce.application.integration.MarketplaceIntegrationFactory;
import com.atelie.ecommerce.application.service.ai.GeminiIntegrationService;
import com.atelie.ecommerce.infrastructure.persistence.integration.repository.JpaMarketplaceIntegrationRepository;
import com.atelie.ecommerce.infrastructure.service.media.CloudinaryService;
import com.atelie.ecommerce.infrastructure.persistence.cart.JpaCartItemRepository;
import com.atelie.ecommerce.infrastructure.persistence.order.JpaOrderItemRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import com.atelie.ecommerce.infrastructure.persistence.service.jpa.JpaServiceProviderRepository;
import com.atelie.ecommerce.domain.inventory.MovementType;
import com.atelie.ecommerce.application.service.inventory.InventoryService;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private JpaProductRepository productRepository;

    @Mock
    private JpaCategoryRepository categoryRepository;

    @Mock
    private JpaProductVariantRepository variantRepository;

    @Mock
    private GtinGeneratorService gtinGenerator;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @Mock
    private InventoryService inventoryService;

    @Mock
    private JpaServiceProviderRepository providerRepository;

    @Mock
    private DynamicConfigService configService;

    @Mock
    private MarketplaceIntegrationFactory marketplaceFactory;

    @Mock
    private JpaMarketplaceIntegrationRepository marketplaceRepository;

    @Mock
    private GeminiIntegrationService geminiIntegrationService;

    @Mock
    private CloudinaryService cloudinaryService;

    @Mock
    private JpaOrderItemRepository orderItemRepository;

    @Mock
    private JpaCartItemRepository cartItemRepository;

    @InjectMocks
    private ProductService productService;

    @Test
    void saveProduct_NewProduct_ShouldCreateDefaultVariantAndPublishEvent() {
        // Arrange
        UUID categoryId = UUID.randomUUID();
        Product productRequest = Product.builder()
                .name("Test Product")
                .price(BigDecimal.TEN)
                .categoryId(categoryId)
                .build();

        CategoryEntity category = new CategoryEntity();
        category.setId(categoryId);

        when(categoryRepository.findById(categoryId)).thenReturn(Optional.of(category));
        when(productRepository.save(any(ProductEntity.class))).thenAnswer(invocation -> {
            ProductEntity p = invocation.getArgument(0);
            if (p.getId() == null)
                p.setId(UUID.randomUUID());
            return p;
        });
        lenient().when(gtinGenerator.generateInternalEan13()).thenReturn("1234567890123");
        when(providerRepository.findByCode(any())).thenReturn(Optional.empty());

        // Act
        Product result = productService.saveProduct(productRequest, null);

        // Assert
        assertNotNull(result.getId());
        assertEquals("Test Product", result.getName());

        // Verify Event
        verify(eventPublisher).publishEvent(any(ProductSavedEvent.class));
    }

    @Test
    void updateProduct_ExistingProduct_ShouldUpdateFieldsAndPublishEvent() {
        // Arrange
        UUID id = UUID.randomUUID();
        ProductEntity existingEntity = new ProductEntity();
        existingEntity.setId(id);
        existingEntity.setName("Old Name");
        existingEntity.setPrice(BigDecimal.TEN);

        Product details = Product.builder()
                .name("New Name")
                .price(BigDecimal.valueOf(200))
                .build();

        when(productRepository.findByIdWithLock(id)).thenReturn(Optional.of(existingEntity));
        when(productRepository.save(any(ProductEntity.class))).thenAnswer(i -> i.getArgument(0));

        // Act
        Product result = productService.updateProduct(id, details, null);

        // Assert
        assertEquals("New Name", result.getName());
        assertEquals(BigDecimal.valueOf(200), result.getPrice());
        verify(productRepository).save(existingEntity);
        verify(eventPublisher).publishEvent(any(ProductSavedEvent.class));
    }

    @Test
    void updateProduct_WithVariants_ShouldSyncVariants() {
        // Arrange
        UUID productId = UUID.randomUUID();
        ProductEntity existingEntity = new ProductEntity();
        existingEntity.setId(productId);
        existingEntity.setName("Product");
        existingEntity.setPrice(BigDecimal.TEN);
        existingEntity.setVariants(new LinkedHashSet<>());

        ProductVariantEntity existingVariantEntity = new ProductVariantEntity();
        existingVariantEntity.setId(UUID.randomUUID());
        existingVariantEntity.setSku("OLD-SKU");
        existingVariantEntity.setStockQuantity(5);
        existingVariantEntity.setProduct(existingEntity);
        existingEntity.getVariants().add(existingVariantEntity);

        ProductVariant updatedVariant = ProductVariant.builder()
                .id(existingVariantEntity.getId())
                .sku("UPDATED-SKU")
                .stockQuantity(10)
                .price(BigDecimal.valueOf(150))
                .build();

        ProductVariant newVariant = ProductVariant.builder()
                .sku("NEW-SKU")
                .stockQuantity(20)
                .build();

        Product details = Product.builder()
                .name("Product")
                .price(BigDecimal.TEN)
                .variants(List.of(updatedVariant, newVariant))
                .build();

        when(productRepository.findByIdWithLock(productId)).thenReturn(Optional.of(existingEntity));
        when(productRepository.save(any(ProductEntity.class))).thenAnswer(i -> i.getArgument(0));
        lenient().when(gtinGenerator.generateInternalEan13()).thenReturn("1234567890123");

        // Act
        Product result = productService.updateProduct(productId, details, null);

        // Assert
        assertEquals(2, result.getVariants().size());
        
        ProductVariant v1 = result.getVariants().stream()
            .filter(v -> v.getSku().equals("UPDATED-SKU")).findFirst().orElseThrow();
        assertEquals(BigDecimal.valueOf(150), v1.getPrice());
        assertEquals(10, v1.getStockQuantity());

        ProductVariant v2 = result.getVariants().stream()
            .filter(v -> v.getSku().equals("NEW-SKU")).findFirst().orElseThrow();
        assertEquals(20, v2.getStockQuantity());
        
        verify(inventoryService).addMovement(eq(existingVariantEntity.getId()), eq(MovementType.IN), eq(5), anyString(), anyString());
        verify(inventoryService).addMovement(any(UUID.class), eq(MovementType.IN), eq(20), anyString(), anyString());
    }

    @Test
    void saveProduct_WithMultipleVariants_ShouldMaintainIndependence() {
        // Arrange
        UUID categoryId = UUID.randomUUID();
        
        ProductVariant v1 = ProductVariant.builder()
                .sku("SKU-1")
                .name("Variant A Title")
                .description("Variant A Description")
                .price(BigDecimal.valueOf(15))
                .build();

        ProductVariant v2 = ProductVariant.builder()
                .sku("SKU-2")
                .name("Variant B Title")
                .description("Variant B Description")
                .price(BigDecimal.valueOf(20))
                .build();

        Product productRequest = Product.builder()
                .name("Main Product")
                .description("Main Description")
                .price(BigDecimal.TEN)
                .categoryId(categoryId)
                .variants(List.of(v1, v2))
                .build();

        CategoryEntity category = new CategoryEntity();
        category.setId(categoryId);

        when(categoryRepository.findById(categoryId)).thenReturn(Optional.of(category));
        when(productRepository.save(any(ProductEntity.class))).thenAnswer(i -> i.getArgument(0));
        when(gtinGenerator.generateInternalEan13()).thenReturn("123");
        when(providerRepository.findByCode(any())).thenReturn(Optional.empty());

        // Act
        Product result = productService.saveProduct(productRequest, null);

        // Assert
        assertEquals(2, result.getVariants().size());
        
        ProductVariant rv1 = result.getVariants().stream().filter(v -> v.getSku().equals("SKU-1")).findFirst().get();
        ProductVariant rv2 = result.getVariants().stream().filter(v -> v.getSku().equals("SKU-2")).findFirst().get();

        assertEquals("Variant A Title", rv1.getName());
        assertEquals("Variant A Description", rv1.getDescription());
        assertEquals("Variant B Title", rv2.getName());
        assertEquals("Variant B Description", rv2.getDescription());
    }

    @Test
    void updateProduct_ProductNotFound_ShouldThrowException() {
        // Arrange
        UUID productId = UUID.randomUUID();
        Product updates = Product.builder().build();

        when(productRepository.findByIdWithLock(productId)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(NotFoundException.class, () -> productService.updateProduct(productId, updates));

        verify(productRepository, never()).save(any());
        verify(eventPublisher, never()).publishEvent(any());
    }
}

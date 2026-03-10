package com.atelie.ecommerce.application.service.catalog.product;

import com.atelie.ecommerce.api.common.exception.NotFoundException;
import com.atelie.ecommerce.domain.catalog.event.ProductSavedEvent;
import com.atelie.ecommerce.infrastructure.persistence.category.CategoryEntity;
import com.atelie.ecommerce.infrastructure.persistence.category.CategoryRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import com.atelie.ecommerce.infrastructure.persistence.service.jpa.ServiceProviderJpaRepository;
import com.atelie.ecommerce.domain.inventory.MovementType;
import com.atelie.ecommerce.application.service.inventory.InventoryService;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.HashSet;
import java.util.LinkedHashSet;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private ProductVariantRepository variantRepository;

    @Mock
    private GtinGeneratorService gtinGenerator;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @Mock
    private InventoryService inventoryService;

    @Mock
    private ServiceProviderJpaRepository providerRepository;

    @InjectMocks
    private ProductService productService;

    @Test
    void saveProduct_NewProduct_ShouldCreateDefaultVariantAndPublishEvent() {
        // Arrange
        UUID categoryId = UUID.randomUUID();
        ProductEntity newProduct = new ProductEntity();
        newProduct.setName("Test Product");
        newProduct.setPrice(BigDecimal.TEN);

        CategoryEntity category = new CategoryEntity();
        category.setId(categoryId);

        when(categoryRepository.findById(categoryId)).thenReturn(Optional.of(category));
        when(productRepository.save(any(ProductEntity.class))).thenAnswer(invocation -> {
            ProductEntity p = invocation.getArgument(0);
            if (p.getId() == null)
                p.setId(UUID.randomUUID()); // Simulate DB generation
            return p;
        });
        when(gtinGenerator.generateInternalEan13()).thenReturn("1234567890123");
        when(providerRepository.findByCode(any())).thenReturn(Optional.empty());

        // Act
        ProductEntity result = productService.saveProduct(newProduct, categoryId);

        // Assert
        assertNotNull(result.getId());
        assertEquals(category, result.getCategory());

        // Verify Variant Creation
        verify(variantRepository).save(any(ProductVariantEntity.class));

        // Verify Event
        verify(eventPublisher).publishEvent(any(ProductSavedEvent.class));
    }

    @Test
    void updateProduct_ExistingProduct_ShouldUpdateFieldsAndPublishEvent() {
        // Arrange
        UUID id = UUID.randomUUID();
        ProductEntity existing = new ProductEntity();
        existing.setId(id);
        existing.setName("Old Name");
        existing.setPrice(BigDecimal.TEN);
        existing.setMarketplaces(new HashSet<>());
        existing.setVariants(new LinkedHashSet<>());

        ProductEntity details = new ProductEntity();
        details.setName("New Name");
        details.setPrice(BigDecimal.valueOf(200));

        when(productRepository.findByIdWithLock(id)).thenReturn(Optional.of(existing));
        when(productRepository.save(any(ProductEntity.class))).thenAnswer(i -> i.getArgument(0));

        // Act
        ProductEntity result = productService.updateProduct(id, details, null, null);

        // Assert
        assertEquals("New Name", result.getName());
        assertEquals(BigDecimal.valueOf(200), result.getPrice());
        assertNotNull(result.getUpdatedAt()); // Should be updated
        verify(productRepository).save(existing);
        verify(eventPublisher).publishEvent(any(ProductSavedEvent.class));
    }

    @Test
    void updateProduct_WithVariants_ShouldSyncVariants() {
        // Arrange
        UUID productId = UUID.randomUUID();
        ProductEntity existing = new ProductEntity();
        existing.setId(productId);
        existing.setName("Product");
        existing.setPrice(BigDecimal.TEN);
        existing.setVariants(new LinkedHashSet<>());

        ProductVariantEntity existingVariant = new ProductVariantEntity();
        existingVariant.setId(UUID.randomUUID());
        existingVariant.setSku("OLD-SKU");
        existingVariant.setStockQuantity(5);
        existing.getVariants().add(existingVariant);

        ProductVariantEntity updatedVariant = new ProductVariantEntity();
        updatedVariant.setId(existingVariant.getId());
        updatedVariant.setSku("UPDATED-SKU");
        updatedVariant.setStockQuantity(10);
        updatedVariant.setPrice(BigDecimal.valueOf(150));

        ProductVariantEntity newVariant = new ProductVariantEntity();
        newVariant.setSku("NEW-SKU");
        newVariant.setStockQuantity(20);

        List<ProductVariantEntity> newVariantsList = List.of(updatedVariant, newVariant);

        when(productRepository.findByIdWithLock(productId)).thenReturn(Optional.of(existing));
        when(productRepository.save(any(ProductEntity.class))).thenAnswer(i -> i.getArgument(0));
        when(gtinGenerator.generateInternalEan13()).thenReturn("1234567890123");

        // Act
        ProductEntity result = productService.updateProduct(productId, existing, newVariantsList, null);

        // Assert
        assertEquals(2, result.getVariants().size());
        
        ProductVariantEntity v1 = result.getVariants().stream()
            .filter(v -> v.getSku().equals("UPDATED-SKU")).findFirst().orElseThrow();
        assertEquals(BigDecimal.valueOf(150), v1.getPrice());
        assertEquals(10, v1.getStockQuantity());

        ProductVariantEntity v2 = result.getVariants().stream()
            .filter(v -> v.getSku().equals("NEW-SKU")).findFirst().orElseThrow();
        assertEquals(20, v2.getStockQuantity());
        
        verify(inventoryService).addMovement(eq(existingVariant.getId()), eq(MovementType.IN), eq(5), anyString(), anyString());
        verify(inventoryService).addMovement(any(UUID.class), eq(MovementType.IN), eq(20), anyString(), anyString());
    }

    @Test
    void updateProduct_ProductNotFound_ShouldThrowException() {
        // Arrange
        UUID productId = UUID.randomUUID();
        ProductEntity updates = new ProductEntity();

        when(productRepository.findByIdWithLock(productId)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(NotFoundException.class, () -> productService.updateProduct(productId, updates));

        verify(productRepository, never()).save(any());
        verify(eventPublisher, never()).publishEvent(any());
    }
}

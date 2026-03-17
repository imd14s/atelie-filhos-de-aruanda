package com.atelie.ecommerce.application.service.catalog.product;

import com.atelie.ecommerce.api.common.exception.NotFoundException;
import com.atelie.ecommerce.domain.catalog.event.ProductSavedEvent;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.domain.catalog.model.ProductMedia;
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
        lenient().when(providerRepository.findByCode(any())).thenReturn(Optional.empty());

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
        existingEntity.ensureMainVariant(); // Garantir que tem variante para não dar 500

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
        assertEquals(0, BigDecimal.valueOf(200).compareTo(result.getPrice()));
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
        existingVariantEntity.setPrice(BigDecimal.TEN);
        existingVariantEntity.setProduct(existingEntity);
        existingVariantEntity.setIsMain(true);
        existingEntity.getVariants().add(existingVariantEntity);
        existingEntity.setParentVariantId(existingVariantEntity.getId());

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
        assertEquals(0, BigDecimal.valueOf(150).compareTo(v1.getPrice()));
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
        lenient().when(gtinGenerator.generateInternalEan13()).thenReturn("123");
        lenient().when(providerRepository.findByCode(any())).thenReturn(Optional.empty());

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
    void findById_ProductWithNoVariants_ShouldHandleGracefully() {
        // Arrange
        UUID productId = UUID.randomUUID();
        ProductEntity entity = new ProductEntity();
        entity.setId(productId);
        entity.setName("No Variant Product");
        entity.setVariants(new java.util.HashSet<>()); // Empty variants

        when(productRepository.findById(productId)).thenReturn(Optional.of(entity));
        when(productRepository.findByIdWithLock(productId)).thenReturn(Optional.of(entity));

        // Act
        Product result = productService.findById(productId);

        // Assert
        assertNotNull(result);
        assertEquals(productId, result.getId());
        assertEquals(0, result.getStockQuantity());
        assertTrue(result.getVariants().isEmpty());
        assertNull(result.getPrice());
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
    @Test
    void saveProduct_WithEmptySku_ShouldGenerateSku() {
        // Arrange
        UUID productId = UUID.randomUUID();
        Product productRequest = Product.builder()
                .id(productId)
                .name("Product Without SKU")
                .price(BigDecimal.TEN)
                .variants(List.of(
                        ProductVariant.builder().sku("").name("Variant 1").price(BigDecimal.TEN).build(),
                        ProductVariant.builder().sku(null).name("Variant 2").price(BigDecimal.TEN).build()
                ))
                .build();

        when(productRepository.save(any(ProductEntity.class))).thenAnswer(i -> i.getArgument(0));
        lenient().when(gtinGenerator.generateInternalEan13()).thenReturn("123");
        lenient().when(providerRepository.findByCode(any())).thenReturn(Optional.empty());

        // Act
        Product result = productService.saveProduct(productRequest, null);

        // Assert
        assertEquals(2, result.getVariants().size());
        for (ProductVariant v : result.getVariants()) {
            assertNotNull(v.getSku());
            assertFalse(v.getSku().isBlank());
            assertTrue(v.getSku().startsWith("SKU-"));
        }
    }

    @Test
    void updateProduct_WithEmptySku_ShouldMaintainOrGenerateSku() {
        // Arrange
        UUID productId = UUID.randomUUID();
        ProductEntity existingEntity = new ProductEntity();
        existingEntity.setId(productId);
        existingEntity.setVariants(new LinkedHashSet<>());

        ProductVariantEntity ve1 = new ProductVariantEntity();
        ve1.setId(UUID.randomUUID());
        ve1.setSku("ORIGINAL-SKU");
        ve1.setPrice(BigDecimal.TEN);
        ve1.setProduct(existingEntity);
        existingEntity.getVariants().add(ve1);
        existingEntity.setParentVariantId(ve1.getId());

        ProductVariant update1 = ProductVariant.builder()
                .id(ve1.getId())
                .sku("") // Enviado vazio
                .name("Updated Name")
                .build();
        
        ProductVariant update2 = ProductVariant.builder() // Nova variante sem SKU
                .sku(null)
                .name("New Variant")
                .build();

        Product details = Product.builder()
                .name("Product")
                .variants(List.of(update1, update2))
                .build();

        when(productRepository.findByIdWithLock(productId)).thenReturn(Optional.of(existingEntity));
        when(productRepository.save(any(ProductEntity.class))).thenAnswer(i -> i.getArgument(0));
        lenient().when(gtinGenerator.generateInternalEan13()).thenReturn("123");

        // Act
        Product result = productService.updateProduct(productId, details, null);

        // Assert
        ProductVariant v1 = result.getVariants().stream().filter(v -> v.getId().equals(ve1.getId())).findFirst().get();
        assertEquals("ORIGINAL-SKU", v1.getSku(), "SKU original deve ser mantido se o novo for vazio");
        
        ProductVariant v2 = result.getVariants().stream().filter(v -> v.getName().equals("New Variant")).findFirst().get();
        assertNotNull(v2.getSku());
        assertTrue(v2.getSku().startsWith("SKU-"), "Nova variante deve ter SKU gerado");
    }

    @Test
    void saveProduct_WithImages_ShouldHandleCoversCorrectyPerVariant() {
        // Arrange
        UUID productId = UUID.randomUUID();
        ProductVariant v1 = ProductVariant.builder()
                .sku("SKU-1")
                .media(List.of(
                    ProductMedia.builder().url("img1.jpg").type("IMAGE").isMain(false).build(),
                    ProductMedia.builder().url("img2.jpg").type("IMAGE").isMain(false).build()
                )) // Nenhuma marcada explicitamente
                .build();
        
        ProductVariant v2 = ProductVariant.builder()
                .sku("SKU-2")
                .media(List.of(
                    ProductMedia.builder().url("img3.jpg").type("IMAGE").isMain(false).build(),
                    ProductMedia.builder().url("img4.jpg").type("IMAGE").isMain(true).build()
                ))
                .imageUrl("img4.jpg") // img4 é capa
                .build();

        Product productRequest = Product.builder()
                .name("Product Cover Test")
                .variants(List.of(v1, v2))
                .build();

        when(productRepository.save(any(ProductEntity.class))).thenAnswer(i -> {
            ProductEntity p = i.getArgument(0);
            p.setId(productId);
            p.getVariants().forEach(v -> {
                if (v.getId() == null) v.setId(UUID.randomUUID());
            });
            return p;
        });
        lenient().when(gtinGenerator.generateInternalEan13()).thenReturn("123");

        // Act
        Product result = productService.saveProduct(productRequest, null);

        // Assert
        assertEquals(2, result.getVariants().size());
        
        // V1: Deve ter img1 como capa (primeira automática)
        ProductVariant rv1 = result.getVariants().stream().filter(v -> v.getSku().equals("SKU-1")).findFirst().get();
        assertEquals("img1.jpg", rv1.getImageUrl());
        
        // V2: Deve ter img4 como capa (solicitada)
        ProductVariant rv2 = result.getVariants().stream().filter(v -> v.getSku().equals("SKU-2")).findFirst().get();
        assertEquals("img4.jpg", rv2.getImageUrl());
    }

    @Test
    void saveProduct_MultipleVariantsSetAsMain_ShouldKeepOnlyOne() {
        // Arrange
        ProductVariant v1 = ProductVariant.builder().sku("SKU-1").isMain(true).build();
        ProductVariant v2 = ProductVariant.builder().sku("SKU-2").isMain(true).build();

        Product productRequest = Product.builder()
                .name("Main Variant Test")
                .variants(List.of(v1, v2))
                .build();

        when(productRepository.save(any(ProductEntity.class))).thenAnswer(i -> i.getArgument(0));
        lenient().when(gtinGenerator.generateInternalEan13()).thenReturn("123");

        // Act
        Product result = productService.saveProduct(productRequest, null);

        // Assert
        long mainCount = result.getVariants().stream().filter(v -> Boolean.TRUE.equals(v.getIsMain())).count();
        assertEquals(1, mainCount, "Deve haver exatamente uma variante principal");
    }

    @Test
    void updateProduct_ChangeMainVariant_ShouldCorrectlyUpdateFlagsAndParentId() {
        // Arrange
        UUID productId = UUID.randomUUID();
        UUID v1Id = UUID.randomUUID();
        UUID v2Id = UUID.randomUUID();

        ProductEntity existingEntity = new ProductEntity();
        existingEntity.setId(productId);
        existingEntity.setParentVariantId(v1Id);

        ProductVariantEntity ve1 = new ProductVariantEntity();
        ve1.setId(v1Id);
        ve1.setSku("SKU-1");
        ve1.setIsMain(true);
        ve1.setProduct(existingEntity);

        ProductVariantEntity ve2 = new ProductVariantEntity();
        ve2.setId(v2Id);
        ve2.setSku("SKU-2");
        ve2.setIsMain(false);
        ve2.setProduct(existingEntity);

        existingEntity.setVariants(new LinkedHashSet<>(List.of(ve1, ve2)));

        ProductVariant v1Update = ProductVariant.builder().id(v1Id).sku("SKU-1").isMain(false).build();
        ProductVariant v2Update = ProductVariant.builder().id(v2Id).sku("SKU-2").isMain(true).build();

        Product details = Product.builder()
                .name("Updated Product")
                .variants(List.of(v1Update, v2Update))
                .build();

        when(productRepository.findByIdWithLock(productId)).thenReturn(Optional.of(existingEntity));
        when(productRepository.save(any(ProductEntity.class))).thenAnswer(i -> i.getArgument(0));

        // Act
        productService.updateProduct(productId, details, null);

        // Assert
        assertEquals(v2Id, existingEntity.getParentVariantId(), "Parent variant ID deve ser v2");
        
        ProductVariantEntity resultV1 = existingEntity.getVariants().stream().filter(v -> v.getId().equals(v1Id)).findFirst().get();
        ProductVariantEntity resultV2 = existingEntity.getVariants().stream().filter(v -> v.getId().equals(v2Id)).findFirst().get();
        
        assertNotNull(resultV1.getIsMain());
        assertNotNull(resultV2.getIsMain());
        assertFalse(resultV1.getIsMain(), "V1 não deve mais ser principal");
        assertTrue(resultV2.getIsMain(), "V2 deve ser a principal");
    }
}

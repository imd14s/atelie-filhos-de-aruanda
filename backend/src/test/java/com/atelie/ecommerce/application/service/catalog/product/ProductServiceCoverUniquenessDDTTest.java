package com.atelie.ecommerce.application.service.catalog.product;

import com.atelie.ecommerce.application.service.inventory.InventoryService;
import com.atelie.ecommerce.domain.catalog.gateway.CategoryGateway;
import com.atelie.ecommerce.domain.catalog.gateway.ProductGateway;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.domain.catalog.model.ProductMedia;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductMediaEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.mapper.ProductPersistenceMapper;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductVariantRepository;
import com.atelie.ecommerce.infrastructure.persistence.service.jpa.JpaServiceProviderRepository;
import com.atelie.ecommerce.infrastructure.service.media.CloudinaryService;
import com.atelie.ecommerce.application.service.ai.AiContentService;
import com.atelie.ecommerce.domain.common.validation.SecurityValidator;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.quality.Strictness;
import org.mockito.junit.jupiter.MockitoSettings;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ProductServiceCoverUniquenessDDTTest {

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
                .price(entity.getPrice())
                .stockQuantity(entity.calculateTotalStockQuantity())
                .imageUrl(entity.getImageUrl())
                .parentVariantId(entity.getParentVariantId())
                .variants(entity.getVariants() != null ? entity.getVariants().stream()
                    .map(v -> ProductVariant.builder()
                        .id(v.getId())
                        .sku(v.getSku())
                        .name(v.getName())
                        .price(v.getPrice())
                        .stockQuantity(v.getStockQuantity())
                        .isMain(v.getIsMain())
                        .imageUrl(v.getImageUrl())
                        .media(v.getMedia() != null ? v.getMedia().stream()
                            .map(m -> ProductMedia.builder()
                                .url(m.getUrl())
                                .type(m.getType())
                                .isMain(m.getIsCover())
                                .build())
                            .toList() : List.of())
                        .build())
                    .toList() : List.of())
                .build();
        });
    }

    @Test
    @DisplayName("UC01: Save product with multiple variants - each variant should have exactly one cover")
    void saveProduct_MultipleVariants_ShouldHaveOneCoverPerVariant() {
        List<ProductVariant> variants = new ArrayList<>();
        
        UUID var1Id = UUID.randomUUID();
        UUID var2Id = UUID.randomUUID();
        
        variants.add(ProductVariant.builder()
                .id(var1Id)
                .name("Variant Red")
                .sku("SKU-RED")
                .price(new BigDecimal("100.00"))
                .stockQuantity(10)
                .imageUrl("red-image.jpg")
                .media(List.of(
                    ProductMedia.builder().url("red-1.jpg").type("IMAGE").isMain(true).build(),
                    ProductMedia.builder().url("red-2.jpg").type("IMAGE").isMain(false).build()
                ))
                .build());
        
        variants.add(ProductVariant.builder()
                .id(var2Id)
                .name("Variant Blue")
                .sku("SKU-BLUE")
                .price(new BigDecimal("120.00"))
                .stockQuantity(5)
                .imageUrl("blue-image.jpg")
                .media(List.of(
                    ProductMedia.builder().url("blue-1.jpg").type("IMAGE").isMain(false).build(),
                    ProductMedia.builder().url("blue-2.jpg").type("IMAGE").isMain(true).build()
                ))
                .build());
        
        Product productRequest = Product.builder()
                .name("Test Product")
                .parentVariantId(var1Id)
                .variants(variants)
                .build();
        
        when(productGateway.save(any(ProductEntity.class))).thenAnswer(inv -> inv.getArgument(0));
        
        Product result = productService.saveProduct(productRequest, null);
        
        assertNotNull(result);
        assertNotNull(result.getVariants());
        
        for (ProductVariant variant : result.getVariants()) {
            long coverCount = variant.getMedia().stream()
                .filter(ProductMedia::isMain)
                .count();
            assertEquals(1, coverCount, 
                "Variant " + variant.getName() + " should have exactly one cover, but had " + coverCount);
        }
    }

    @Test
    @DisplayName("UC02: Save product with multiple images but no cover - first image should become cover")
    void saveProduct_NoCoverSpecified_FirstImageShouldBecomeCover() {
        List<ProductVariant> variants = new ArrayList<>();
        
        variants.add(ProductVariant.builder()
                .name("Single Variant")
                .sku("SKU-NO-COVER")
                .price(new BigDecimal("50.00"))
                .stockQuantity(10)
                .media(List.of(
                    ProductMedia.builder().url("img1.jpg").type("IMAGE").isMain(false).build(),
                    ProductMedia.builder().url("img2.jpg").type("IMAGE").isMain(false).build(),
                    ProductMedia.builder().url("img3.jpg").type("IMAGE").isMain(false).build()
                ))
                .build());
        
        Product productRequest = Product.builder()
                .name("No Cover Product")
                .variants(variants)
                .build();
        
        when(productGateway.save(any(ProductEntity.class))).thenAnswer(inv -> inv.getArgument(0));
        
        Product result = productService.saveProduct(productRequest, null);
        
        assertNotNull(result);
        assertFalse(result.getVariants().isEmpty());
        
        ProductVariant variant = result.getVariants().get(0);
        Optional<ProductMedia> coverMedia = variant.getMedia().stream()
            .filter(ProductMedia::isMain)
            .findFirst();
        
        assertTrue(coverMedia.isPresent(), "First image should become cover when no cover is specified");
        assertEquals("img1.jpg", coverMedia.get().getUrl());
    }

    @Test
    @DisplayName("UC03: Update product - changing cover should keep only one cover per variant")
    void updateProduct_ChangingCover_ShouldMaintainOnlyOneCoverPerVariant() {
        ProductEntity existingEntity = ProductEntity.builder()
                .id(UUID.randomUUID())
                .name("Existing Product")
                .build();
        
        UUID variantId = UUID.randomUUID();
        ProductVariantEntity variantEntity = ProductVariantEntity.builder()
                .id(variantId)
                .name("Test Variant")
                .sku("SKU-UPDATE")
                .price(new BigDecimal("100.00"))
                .build();
        
        ProductMediaEntity media1 = ProductMediaEntity.builder()
                .url("old-cover.jpg")
                .type("IMAGE")
                .isCover(true)
                .variant(variantEntity)
                .build();
        
        ProductMediaEntity media2 = ProductMediaEntity.builder()
                .url("old-secondary.jpg")
                .type("IMAGE")
                .isCover(false)
                .variant(variantEntity)
                .build();
        
        Set<ProductMediaEntity> mediaSet = new LinkedHashSet<>();
        mediaSet.add(media1);
        mediaSet.add(media2);
        variantEntity.setMedia(mediaSet);
        
        existingEntity.setParentVariantId(variantId);
        existingEntity.setVariants(new ArrayList<>());
        existingEntity.getVariants().add(variantEntity);
        
        lenient().when(entityManager.find(any(), any())).thenReturn(existingEntity);
        
        when(productGateway.findByIdWithLock(existingEntity.getId()))
            .thenReturn(Optional.of(existingEntity));
        when(productGateway.save(any(ProductEntity.class))).thenAnswer(inv -> inv.getArgument(0));
        
        List<ProductVariant> newVariants = new ArrayList<>();
        ProductMedia newMedia = ProductMedia.builder()
                .url("new-cover.jpg")
                .type("IMAGE")
                .isMain(true)
                .build();
        
        newVariants.add(ProductVariant.builder()
                .id(variantEntity.getId())
                .name("Updated Variant")
                .sku("SKU-UPDATED")
                .price(new BigDecimal("150.00"))
                .media(List.of(newMedia))
                .build());
        
        Product updateRequest = Product.builder()
                .id(existingEntity.getId())
                .name("Updated Product")
                .parentVariantId(variantEntity.getId())
                .variants(newVariants)
                .build();
        
        Product result = productService.updateProduct(existingEntity.getId(), updateRequest, null);
        
        assertNotNull(result);
        assertNotNull(result.getVariants());
        
        for (ProductVariant variant : result.getVariants()) {
            long coverCount = variant.getMedia().stream()
                .filter(ProductMedia::isMain)
                .count();
            assertEquals(1, coverCount, 
                "Variant should have exactly one cover after update");
        }
    }

    @Test
    @DisplayName("UC04: Video should never become cover even if marked as main")
    void saveProduct_VideoMarkedAsMain_ShouldNotBecomeCover() {
        List<ProductVariant> variants = new ArrayList<>();
        
        variants.add(ProductVariant.builder()
                .name("Video Variant")
                .sku("SKU-VIDEO")
                .price(new BigDecimal("80.00"))
                .stockQuantity(5)
                .media(List.of(
                    ProductMedia.builder().url("video.mp4").type("VIDEO").isMain(true).build(),
                    ProductMedia.builder().url("image1.jpg").type("IMAGE").isMain(false).build()
                ))
                .build());
        
        Product productRequest = Product.builder()
                .name("Product With Video")
                .variants(variants)
                .build();
        
        when(productGateway.save(any(ProductEntity.class))).thenAnswer(inv -> inv.getArgument(0));
        
        Product result = productService.saveProduct(productRequest, null);
        
        assertNotNull(result);
        
        ProductVariant variant = result.getVariants().get(0);
        Optional<ProductMedia> coverMedia = variant.getMedia().stream()
            .filter(ProductMedia::isMain)
            .findFirst();
        
        assertTrue(coverMedia.isPresent(), "Should have a cover");
        
        ProductMedia actualCover = coverMedia.get();
        assertEquals("IMAGE", actualCover.getType(), 
            "Video should not become cover, even if marked as main");
        assertEquals("image1.jpg", actualCover.getUrl());
    }

    @Test
    @DisplayName("UC05: Setting multiple covers in same variant should keep only first one")
    void saveProduct_MultipleCoversInSameVariant_FirstOneShouldWin() {
        List<ProductVariant> variants = new ArrayList<>();
        
        variants.add(ProductVariant.builder()
                .name("Multi Cover Variant")
                .sku("SKU-MULTI")
                .price(new BigDecimal("90.00"))
                .stockQuantity(8)
                .media(List.of(
                    ProductMedia.builder().url("cover1.jpg").type("IMAGE").isMain(true).build(),
                    ProductMedia.builder().url("cover2.jpg").type("IMAGE").isMain(true).build(),
                    ProductMedia.builder().url("cover3.jpg").type("IMAGE").isMain(true).build()
                ))
                .build());
        
        Product productRequest = Product.builder()
                .name("Multi Cover Product")
                .variants(variants)
                .build();
        
        when(productGateway.save(any(ProductEntity.class))).thenAnswer(inv -> inv.getArgument(0));
        
        Product result = productService.saveProduct(productRequest, null);
        
        assertNotNull(result);
        
        ProductVariant variant = result.getVariants().get(0);
        long coverCount = variant.getMedia().stream()
            .filter(ProductMedia::isMain)
            .count();
        
        assertEquals(1, coverCount, 
            "Multiple covers should be reduced to exactly one");
    }
}
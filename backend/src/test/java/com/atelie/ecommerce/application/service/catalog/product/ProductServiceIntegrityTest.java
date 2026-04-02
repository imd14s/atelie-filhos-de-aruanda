package com.atelie.ecommerce.application.service.catalog.product;

import com.atelie.ecommerce.application.service.inventory.InventoryService;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.domain.catalog.model.ProductMedia;
import com.atelie.ecommerce.infrastructure.persistence.category.CategoryEntity;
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
class ProductServiceIntegrityTest {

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

    @BeforeEach
    void setUp() {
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
                        .build())
                    .toList() : List.of())
                .build();
        });
    }

    @Test
    @DisplayName("UC01 - Integridade de Ciclo de Vida: 4 Variantes, Edição e Promoção de Foto")
    void shouldHandleFullProductLifeCycleCorrectly() {
        // 1. CRIAÇÃO COM 4 VARIANTES
        List<ProductVariant> variants = new ArrayList<>();
        UUID[] variantIds = new UUID[4];
        for (int i = 0; i < 4; i++) {
            variantIds[i] = UUID.randomUUID();
            String imgUrl = "img" + (i + 1) + ".jpg";
            variants.add(ProductVariant.builder()
                    .id(variantIds[i])
                    .name("Variante " + (i + 1))
                    .sku("SKU-INT-" + (i + 1))
                    .price(new BigDecimal(100 + (i * 50)))
                    .stockQuantity(10)
                    .imageUrl(imgUrl)
                    .media(List.of(ProductMedia.builder().url(imgUrl).type("IMAGE").isMain(true).build()))
                    .build());
        }

        Product productRequest = Product.builder()
                .name("Integrity Product")
                .parentVariantId(variantIds[0])
                .variants(variants)
                .build();

        when(productRepository.save(any(ProductEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        Product created = productService.saveProduct(productRequest, null);

        assertNotNull(created);
        assertEquals(4, created.getVariants().size());
        assertEquals("img1.jpg", created.getImageUrl());
        assertEquals(new BigDecimal("100"), created.getPrice());

        // 2. EDIÇÃO: Mudar variante principal para a 3 e alterar sua imagem
        UUID productId = created.getId();
        ProductEntity existingEntity = (ProductEntity) verify(productRepository).save(any(ProductEntity.class));
        reset(productRepository);
        
        when(productRepository.findByIdWithLock(productId)).thenReturn(Optional.of(existingEntity));
        when(productRepository.save(any(ProductEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        List<ProductVariant> updatedVariants = new ArrayList<>(created.getVariants());
        updatedVariants.get(2).setImageUrl("img3-nova.jpg");
        updatedVariants.get(2).setPrice(new BigDecimal("999.00"));

        Product updateRequest = Product.builder()
                .id(productId)
                .name("Integrity Product Updated")
                .parentVariantId(variantIds[2])
                .variants(updatedVariants)
                .build();

        Product updated = productService.updateProduct(productId, updateRequest, null);

        assertNotNull(updated);
        assertEquals(variantIds[2], updated.getParentVariantId());
        assertEquals(new BigDecimal("999.00"), updated.getPrice());
        assertEquals("img3-nova.jpg", updated.getImageUrl());
    }
}

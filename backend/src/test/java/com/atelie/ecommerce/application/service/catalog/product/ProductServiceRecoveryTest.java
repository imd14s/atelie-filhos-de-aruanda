package com.atelie.ecommerce.application.service.catalog.product;

import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.domain.catalog.model.ProductMedia;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductVariantRepository;
import com.atelie.ecommerce.infrastructure.persistence.category.CategoryEntity;
import com.atelie.ecommerce.infrastructure.persistence.category.JpaCategoryRepository;
import com.atelie.ecommerce.infrastructure.service.media.CloudinaryService;
import com.atelie.ecommerce.application.service.inventory.InventoryService;
import com.atelie.ecommerce.infrastructure.persistence.service.jpa.JpaServiceProviderRepository;
import com.atelie.ecommerce.api.config.DynamicConfigService;
import com.atelie.ecommerce.application.integration.MarketplaceIntegrationFactory;
import com.atelie.ecommerce.application.service.ai.GeminiIntegrationService;
import com.atelie.ecommerce.infrastructure.persistence.integration.repository.JpaMarketplaceIntegrationRepository;
import com.atelie.ecommerce.infrastructure.persistence.order.JpaOrderItemRepository;
import com.atelie.ecommerce.infrastructure.persistence.cart.JpaCartItemRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.mapper.ProductPersistenceMapper;
import com.atelie.ecommerce.application.service.analytics.AnalyticsService;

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
class ProductServiceRecoveryTest {

    @Mock
    private JpaProductRepository productRepository;
    @Mock
    private JpaCategoryRepository categoryRepository;
    @Mock
    private JpaProductVariantRepository variantRepository;
    @Mock
    private CloudinaryService cloudinaryService;
    @Mock
    private InventoryService inventoryService;
    @Mock
    private ApplicationEventPublisher eventPublisher;
    @Mock
    private GtinGeneratorService gtinGenerator;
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
    private JpaOrderItemRepository orderItemRepository;
    @Mock
    private jakarta.persistence.EntityManager entityManager;
    @Mock
    private ProductPersistenceMapper persistenceMapper;
    @Mock
    private AnalyticsService analyticsService;

    @InjectMocks
    private ProductService productService;

    private UUID categoryId;

    @BeforeEach
    void setUp() {
        categoryId = UUID.randomUUID();
        mockPersistenceMapper();
    }

    private void mockPersistenceMapper() {
        lenient().when(persistenceMapper.toDomain(any())).thenAnswer(inv -> {
            ProductEntity entity = inv.getArgument(0);
            if (entity == null) return null;
            return Product.builder()
                .id(entity.getId())
                .name(entity.getName())
                .weight(entity.getWeight())
                .height(entity.getHeight())
                .variants(entity.getVariants() != null ? entity.getVariants().stream()
                    .map(v -> ProductVariant.builder()
                        .id(v.getId())
                        .sku(v.getSku())
                        .name(v.getName())
                        .weight(v.getWeight())
                        .height(v.getHeight())
                        .build())
                    .toList() : List.of())
                .build();
        });
    }

    @Test
    @DisplayName("Garante que dimensões são herdadas do produto pai se nulas na variante")
    void shouldInheritDimensionsFromParentProduct() {
        BigDecimal parentWeight = new BigDecimal("1.50");
        BigDecimal parentHeight = new BigDecimal("10.0");
        
        ProductVariant variantDTO = ProductVariant.builder()
                .sku("VAR-INHERIT")
                .name("Variante")
                .price(new BigDecimal("100.0"))
                .active(true)
                // Dimensões nulas aqui para testar herança
                .weight(null)
                .height(null)
                .build();

        Product productDTO = Product.builder()
                .name("Produto Pai")
                .categoryId(categoryId)
                .weight(parentWeight)
                .height(parentHeight)
                .variants(Collections.singletonList(variantDTO))
                .build();

        when(categoryRepository.findById(any())).thenReturn(Optional.of(new CategoryEntity()));
        when(productRepository.save(any(ProductEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Product saved = productService.saveProduct(productDTO);
        
        // Verificando se a entidade salva (capturada pelo stub) herdou os valores
        verify(productRepository).save(argThat(entity -> {
            ProductVariantEntity savedVariant = entity.getVariants().iterator().next();
            return parentWeight.equals(savedVariant.getWeight()) && 
                   parentHeight.equals(savedVariant.getHeight());
        }));
    }

    @Test
    @DisplayName("Garante que vídeos são detectados pelo tipo definido no DTO de mídia")
    void shouldDetectVideosByExplicitTypeInMediaDto() {
        String videoUrl = "http://example.com/not-an-extension";
        ProductMedia videoMedia = ProductMedia.builder()
                .url(videoUrl)
                .type("VIDEO")
                .isMain(false)
                .build();

        ProductVariant variantDTO = ProductVariant.builder()
                .sku("VAR-VIDEO")
                .name("Variante com Video")
                .price(new BigDecimal("100.0"))
                .active(true)
                .media(Collections.singletonList(videoMedia))
                .build();

        Product productDTO = Product.builder()
                .name("Produto Video")
                .categoryId(categoryId)
                .variants(Collections.singletonList(variantDTO))
                .build();

        when(categoryRepository.findById(any())).thenReturn(Optional.of(new CategoryEntity()));
        when(productRepository.save(any(ProductEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        productService.saveProduct(productDTO);
        
        // Verificando se a entidade de mídia capturada tem o tipo VIDEO
        verify(productRepository).save(argThat(entity -> {
            ProductVariantEntity savedVariant = entity.getVariants().iterator().next();
            var savedMedia = savedVariant.getMedia().iterator().next();
            return "VIDEO".equalsIgnoreCase(savedMedia.getType());
        }));
    }
}

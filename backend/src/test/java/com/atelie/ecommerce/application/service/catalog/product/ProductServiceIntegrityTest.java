package com.atelie.ecommerce.application.service.catalog.product;

import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductVariantRepository;
import com.atelie.ecommerce.infrastructure.persistence.category.CategoryEntity;
import com.atelie.ecommerce.infrastructure.persistence.category.JpaCategoryRepository;
import com.atelie.ecommerce.infrastructure.service.media.CloudinaryService;
import com.atelie.ecommerce.application.service.inventory.InventoryService;
import com.atelie.ecommerce.domain.inventory.MovementType;
import com.atelie.ecommerce.infrastructure.persistence.service.model.ServiceProviderEntity;
import com.atelie.ecommerce.infrastructure.persistence.service.jpa.JpaServiceProviderRepository;
import com.atelie.ecommerce.api.config.DynamicConfigService;
import com.atelie.ecommerce.application.integration.MarketplaceIntegrationFactory;
import com.atelie.ecommerce.application.service.ai.GeminiIntegrationService;
import com.atelie.ecommerce.infrastructure.persistence.integration.repository.JpaMarketplaceIntegrationRepository;
import com.atelie.ecommerce.infrastructure.persistence.order.JpaOrderItemRepository;
import com.atelie.ecommerce.infrastructure.persistence.cart.JpaCartItemRepository;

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
    private JpaCartItemRepository cartItemRepository;

    @InjectMocks
    private ProductService productService;

    private UUID productId;
    private UUID categoryId;

    @BeforeEach
    void setUp() {
        productId = UUID.randomUUID();
        categoryId = UUID.randomUUID();
    }

    @Test
    @DisplayName("UC01 - Deve criar produto com 4 variantes válidas e garantir integridade dos dados")
    void shouldCreateProductWithFourVariants() {
        // Arrange
        List<ProductVariant> variants = new ArrayList<>();
        for (int i = 1; i <= 4; i++) {
            variants.add(ProductVariant.builder()
                    .id(UUID.randomUUID())
                    .name("Variante " + i)
                    .sku("SKU-" + i)
                    .price(new BigDecimal("100.00"))
                    .stockQuantity(10)
                    .active(true)
                    .imageUrl("http://image.com/" + i + ".jpg")
                    .build());
        }

        Product product = Product.builder()
                .name("Produto Teste")
                .categoryId(categoryId)
                .price(new BigDecimal("100.00"))
                .variants(variants)
                .build();

        CategoryEntity category = new CategoryEntity();
        category.setId(categoryId);
        when(categoryRepository.findById(categoryId)).thenReturn(Optional.of(category));

        when(productRepository.save(any(ProductEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        Product saved = productService.saveProduct(product);

        // Assert
        assertNotNull(saved);
        assertEquals(4, saved.getVariants().size());
        // A primeira variante deve ser a "capa" por padrão se nenhuma for definida como pai
        assertEquals("http://image.com/1.jpg", saved.getImageUrl());
        verify(productRepository, times(1)).save(any(ProductEntity.class));
    }

    @Test
    @DisplayName("UC02/UC05 - Deve alternar Variante Pai e atualizar dados do produto (Preço/Imagem)")
    void shouldUpdateProductWhenParentVariantChanges() {
        // Arrange
        UUID variant1Id = UUID.randomUUID();
        UUID variant2Id = UUID.randomUUID();

        ProductVariant v1 = ProductVariant.builder()
                .id(variant1Id)
                .name("V1")
                .price(new BigDecimal("100.00"))
                .imageUrl("img1.jpg")
                .active(true)
                .build();

        ProductVariant v2 = ProductVariant.builder()
                .id(variant2Id)
                .name("V2")
                .price(new BigDecimal("200.00"))
                .imageUrl("img2.jpg")
                .active(true)
                .build();

        Product product = Product.builder()
                .id(productId)
                .name("Produto")
                .categoryId(categoryId)
                .parentVariantId(variant2Id) // V2 é o pai
                .variants(Arrays.asList(v1, v2))
                .build();

        CategoryEntity category = new CategoryEntity();
        category.setId(categoryId);
        when(categoryRepository.findById(categoryId)).thenReturn(Optional.of(category));

        when(productRepository.save(any(ProductEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        Product saved = productService.saveProduct(product);

        // Assert
        assertEquals(variant2Id, saved.getParentVariantId());
        assertEquals(new BigDecimal("200.00"), saved.getPrice());
        assertEquals("img2.jpg", saved.getImageUrl());
    }

    @Test
    @DisplayName("UC03 - Deve garantir sucessão automática quando a variante pai é removida")
    void shouldHandleSuccessionWhenParentVariantIsRemoved() {
        // Arrange
        UUID variant1Id = UUID.randomUUID();
        UUID variant2Id = UUID.randomUUID();

        ProductVariantEntity ve1 = new ProductVariantEntity();
        ve1.setId(variant1Id);
        ve1.setPrice(new BigDecimal("100.00"));
        ve1.setImageUrl("img1.jpg");
        ve1.setActive(true);

        ProductVariantEntity ve2 = new ProductVariantEntity();
        ve2.setId(variant2Id);
        ve2.setPrice(new BigDecimal("200.00"));
        ve2.setImageUrl("img2.jpg");
        ve2.setActive(true);

        ProductEntity entity = new ProductEntity();
        entity.setId(productId);
        entity.setParentVariantId(variant1Id);
        entity.setVariants(new LinkedHashSet<>(Arrays.asList(ve1, ve2)));
        ve1.setProduct(entity);
        ve2.setProduct(entity);

        // Novo estado: apenas a variante 2 enviada (variante 1 removida)
        ProductVariant v2 = ProductVariant.builder()
                .id(variant2Id)
                .price(new BigDecimal("200.00"))
                .imageUrl("img2.jpg")
                .active(true)
                .build();

        Product product = Product.builder()
                .id(productId)
                .variants(Collections.singletonList(v2))
                .build();

        when(productRepository.findByIdWithLock(productId)).thenReturn(Optional.of(entity));
        when(productRepository.save(any(ProductEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        Product updated = productService.updateProduct(productId, product);

        // Assert
        // Como a variante 1 (antiga pai) sumiu, a variante 2 deve assumir
        assertEquals("img2.jpg", updated.getImageUrl());
        assertEquals(new BigDecimal("200.00"), updated.getPrice());
    }

    @Test
    @DisplayName("EC03 - Deve impedir o uso de vídeo como imagem principal")
    void shouldNotAllowVideoAsMainImage() {
        // Arrange
        CategoryEntity category = new CategoryEntity();
        category.setId(categoryId);
        when(categoryRepository.findById(categoryId)).thenReturn(Optional.of(category));

        ProductVariant v1 = ProductVariant.builder()
                .id(UUID.randomUUID())
                .name("V1")
                .imageUrl("video.mp4") // URL de vídeo
                .active(true)
                .build();

        Product product = Product.builder()
                .name("Produto")
                .categoryId(categoryId)
                .variants(Collections.singletonList(v1))
                .build();

        when(productRepository.save(any(ProductEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));
        
        // Act
        Product saved = productService.saveProduct(product);
        
        // Assert
        // A lógica no ProductService deve ter identificado que é um vídeo e NÃO definido como imageUrl (ou retornado null se for a única)
        assertNull(saved.getImageUrl(), "Vídeo não deve ser aceito como capa");
    }

    @Test
    @DisplayName("UC04 - Não deve permitir mais de uma variante como pai")
    void shouldNotAllowMoreThanOneParentVariant() {
        UUID variant1Id = UUID.randomUUID();
        UUID variant2Id = UUID.randomUUID();

        ProductVariant v1 = ProductVariant.builder().id(variant1Id).name("V1").active(true).build();
        ProductVariant v2 = ProductVariant.builder().id(variant2Id).name("V2").active(true).build();

        Product product = Product.builder()
                .id(UUID.randomUUID())
                .name("Produto Teste")
                .categoryId(UUID.randomUUID())
                .parentVariantId(variant1Id)
                .variants(Arrays.asList(v1, v2))
                .build();

        when(categoryRepository.findById(any())).thenReturn(Optional.of(new CategoryEntity()));
        when(productRepository.save(any(ProductEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        Product saved = productService.saveProduct(product);

        // Assert
        long mainCount = saved.getVariants().stream().filter(v -> v.getIsMain() != null && v.getIsMain()).count();
        assertEquals(1, mainCount, "Deve existir exatamente uma variante principal");
    }

    @Test
    @DisplayName("UC05 - Deve lançar erro ao tentar criar produto sem nome (campo obrigatório)")
    void shouldThrowErrorWhenRequiredFieldsAreMissing() {
        Product product = Product.builder()
                .id(UUID.randomUUID())
                // nome faltando
                .categoryId(UUID.randomUUID())
                .build();

        assertThrows(Exception.class, () -> productService.saveProduct(product));
    }
}

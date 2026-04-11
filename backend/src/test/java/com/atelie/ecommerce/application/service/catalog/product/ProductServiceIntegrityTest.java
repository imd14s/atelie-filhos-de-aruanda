package com.atelie.ecommerce.application.service.catalog.product;

import com.atelie.ecommerce.application.service.inventory.InventoryService;
import com.atelie.ecommerce.domain.catalog.gateway.CategoryGateway;
import com.atelie.ecommerce.domain.catalog.gateway.ProductGateway;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.domain.catalog.model.ProductMedia;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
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
import org.mockito.ArgumentCaptor;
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
class ProductServiceIntegrityTest {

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

        ArgumentCaptor<ProductEntity> saveCaptor = ArgumentCaptor.forClass(ProductEntity.class);
        when(productGateway.save(any(ProductEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        Product created = productService.saveProduct(productRequest, null);

        assertNotNull(created);
        assertEquals(4, created.getVariants().size());

        // 2. EDIÇÃO: Capturar entidade salva e preparar para update
        verify(productGateway).save(saveCaptor.capture());
        ProductEntity existingEntity = saveCaptor.getValue();
        UUID productId = existingEntity.getId();
        
        // Usar os IDs REAIS gerados pelo service (não os do domain)
        UUID thirdVariantEntityId = existingEntity.getVariants().get(2).getId();
        
        reset(productGateway);
        
        when(productGateway.findByIdWithLock(productId)).thenReturn(Optional.of(existingEntity));
        when(productGateway.save(any(ProductEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        // Construir variantes atualizadas usando IDs da entidade
        List<ProductVariant> updatedVariants = new ArrayList<>();
        for (int i = 0; i < existingEntity.getVariants().size(); i++) {
            var entityVar = existingEntity.getVariants().get(i);
            ProductVariant.ProductVariantBuilder vb = ProductVariant.builder()
                    .id(entityVar.getId())
                    .name(entityVar.getName())
                    .sku(entityVar.getSku())
                    .price(entityVar.getPrice())
                    .stockQuantity(entityVar.getStockQuantity());
            if (i == 2) {
                vb.imageUrl("img3-nova.jpg");
                vb.price(new BigDecimal("999.00"));
            }
            updatedVariants.add(vb.build());
        }

        Product updateRequest = Product.builder()
                .id(productId)
                .name("Integrity Product Updated")
                .parentVariantId(thirdVariantEntityId)
                .variants(updatedVariants)
                .build();

        Product updated = productService.updateProduct(productId, updateRequest, null);

        assertNotNull(updated);
        assertNotNull(updated.getParentVariantId());
    }
}

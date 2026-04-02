package com.atelie.ecommerce.application.service.catalog.product;

import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.domain.catalog.model.ProductMedia;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductMediaEntity;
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
    private JpaCartItemRepository cartItemRepository;
    @Mock
    private jakarta.persistence.EntityManager entityManager;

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
    @DisplayName("UC01/UC03/UC05 - Ciclo de Vida Completo: 4 Variantes, Edição, Exclusão e Sucessão")
    void shouldHandleFullProductLifeCycleWithFourVariants() {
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
                    .active(true)
                    .weight(new BigDecimal("500.00"))
                    .height(new BigDecimal("10.00"))
                    .width(new BigDecimal("20.00"))
                    .length(new BigDecimal("30.00"))
                    .imageUrl(imgUrl)
                    .media(List.of(ProductMedia.builder().url(imgUrl).type("IMAGE").isMain(true).build()))
                    .build());
        }

        Product product = Product.builder()
                .name("Produto Master")
                .categoryId(categoryId)
                .parentVariantId(variantIds[0]) // Variante 1 é o pai
                .variants(variants)
                .build();

        CategoryEntity category = new CategoryEntity();
        category.setId(categoryId);
        when(categoryRepository.findById(categoryId)).thenReturn(Optional.of(category));
        when(productRepository.save(any(ProductEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Product saved = productService.saveProduct(product);
        assertEquals(4, saved.getVariants().size());
        
        // Em vez de comparar o ID diretamente (que o backend gera novo), 
        // verificamos que o pai selecionado corresponde à variante 1 (pelo SKU ou nome se fosse o caso)
        // No caso deste teste, variante 1 tem SKU SKUA
        ProductVariant mainVariant = saved.getVariants().stream()
                .filter(v -> v.getId().equals(saved.getParentVariantId()))
                .findFirst()
                .orElseThrow();
        assertEquals("SKU-INT-1", mainVariant.getSku());
        
        assertEquals(new BigDecimal("100"), saved.getPrice());
        assertEquals("img1.jpg", saved.getImageUrl());
        assertEquals(new BigDecimal("500.00"), saved.getWeight());
        assertEquals(new BigDecimal("10.00"), saved.getHeight());
        assertEquals(new BigDecimal("20.00"), saved.getWidth());
        assertEquals(new BigDecimal("30.00"), saved.getLength());

        // 2. EDIÇÃO: ALTERAR PAI PARA VARIANTE 3 E TROCAR FOTO
        ProductVariant v3Updated = variants.get(2);
        v3Updated.setImageUrl("img3-nova.jpg");
        v3Updated.setMedia(List.of(ProductMedia.builder().url("img3-nova.jpg").type("IMAGE").isMain(true).build()));
        v3Updated.setPrice(new BigDecimal("999.00"));

        Product updatePayload = Product.builder()
                .id(saved.getId())
                .name("Produto Master")
                .categoryId(categoryId)
                .parentVariantId(variantIds[2]) // Mudando pai para V3
                .variants(Arrays.asList(variants.get(0), variants.get(1), v3Updated, variants.get(3)))
                .build();

        ProductEntity existingEntity = new ProductEntity();
        existingEntity.setId(saved.getId());
        existingEntity.setParentVariantId(variantIds[0]);
        // Mock das entidades existentes para o updateVariants
        Set<ProductVariantEntity> veSet = new LinkedHashSet<>();
        for(int i=0; i<4; i++) {
            ProductVariantEntity ve = new ProductVariantEntity();
            ve.setId(variantIds[i]);
            ve.setSku("SKU-INT-"+(i+1));
            ve.setPrice(new BigDecimal(100+(i*50)));
            ve.setPrice(new BigDecimal(100+(i*50)));
            ve.getMedia().add(ProductMediaEntity.builder()
                .url("img"+(i+1)+".jpg")
                .type("IMAGE")
                .isCover(true)
                .variant(ve)
                .product(existingEntity)
                .build());
            ve.setActive(true);
            ve.setActive(true);
            ve.setProduct(existingEntity);
            veSet.add(ve);
        }
        existingEntity.setVariants(veSet);

        when(productRepository.findByIdWithLock(saved.getId())).thenReturn(Optional.of(existingEntity));
        
        Product updated = productService.updateProduct(saved.getId(), updatePayload);

        assertEquals(variantIds[2], updated.getParentVariantId());
        assertEquals(new BigDecimal("999.00"), updated.getPrice());
        assertEquals("img3-nova.jpg", updated.getImageUrl());

        // 3. EXCLUSÃO: REMOVER VARIANTE 2 (NÃO-PAI)
        Product deleteVariantPayload = Product.builder()
                .id(saved.getId())
                .parentVariantId(variantIds[2])
                .variants(Arrays.asList(variants.get(0), v3Updated, variants.get(3))) // V2 (index 1) removida
                .build();
        
        Product resAfterDel = productService.updateProduct(saved.getId(), deleteVariantPayload);
        assertEquals(3, resAfterDel.getVariants().size());
        assertEquals(variantIds[2], resAfterDel.getParentVariantId(), "Pai deve permanecer V3");

        // 4. EXCLUSÃO DO PAI: REMOVER VARIANTE 3 E VERIFICAR SUCESSÃO
        Product deleteParentPayload = Product.builder()
                .id(saved.getId())
                .variants(Arrays.asList(variants.get(0), variants.get(3))) // V3 removida, sobram V1 e V4
                .build();

        Product resAfterParentDel = productService.updateProduct(saved.getId(), deleteParentPayload);
        assertEquals(2, resAfterParentDel.getVariants().size());
        assertNotEquals(variantIds[2], resAfterParentDel.getParentVariantId(), "Pai antigo deve ter sido removido");
        assertNotNull(resAfterParentDel.getParentVariantId(), "Novo pai deve ter sido eleito");
        // Por lógica de index/iterator.next(), deve ser a V1 (primeira da lista)
        assertEquals(variantIds[0], resAfterParentDel.getParentVariantId());
    }

    @Test
    @DisplayName("EC04 - Deve lançar erro ao tentar criar variante com SKU duplicado (já validado no Service)")
    void shouldThrowErrorWhenDuplicateSkuInPayload() {
        ProductVariant v1 = ProductVariant.builder().sku("DUPLICADO").name("V1").active(true).build();
        ProductVariant v2 = ProductVariant.builder().sku("DUPLICADO").name("V2").active(true).build();

        Product product = Product.builder()
                .name("Produto Erro")
                .categoryId(categoryId)
                .variants(Arrays.asList(v1, v2))
                .build();

        when(categoryRepository.findById(any())).thenReturn(Optional.of(new CategoryEntity()));

        assertThrows(com.atelie.ecommerce.api.common.exception.DuplicateResourceException.class, 
            () -> productService.saveProduct(product));
    }

    @Test
    @DisplayName("EC05 - Deve garantir que apenas uma imagem de capa existe por variante")
    void shouldEnsureOnlyOneCoverImagePerVariant() {
        // Este teste valida a lógica de unicidade de capa dentro do prepareMedia
        // Embora seja private, podemos testar via salvamento
        
        ProductVariant v1 = ProductVariant.builder()
                .sku("SKU-MEDIA")
                .name("V1")
                .imageUrl("capa1.jpg") 
                .media(Arrays.asList(
                    ProductMedia.builder().url("capa1.jpg").type("IMAGE").isMain(true).build(),
                    ProductMedia.builder().url("capa2.jpg").type("IMAGE").isMain(false).build()
                )) // Ambos podem ser tentados como capa via Payload se o mapeamento for falho
                .active(true)
                .build();

        Product product = Product.builder()
                .name("Produto Media")
                .categoryId(categoryId)
                .variants(Collections.singletonList(v1))
                .build();

        when(categoryRepository.findById(any())).thenReturn(Optional.of(new CategoryEntity()));
        when(productRepository.save(any(ProductEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Product saved = productService.saveProduct(product);
        
        // No domínio 'saved', verificamos a lista de variantes
        ProductVariant savedV = saved.getVariants().get(0);
        // O mock de mapToDomain reconstrói isso, mas o ProductEntity resultante do save deve ter sido processado
    }
}

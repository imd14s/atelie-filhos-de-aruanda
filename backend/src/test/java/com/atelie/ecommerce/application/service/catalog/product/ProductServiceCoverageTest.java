package com.atelie.ecommerce.application.service.catalog.product;

import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductMediaEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.category.JpaCategoryRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductVariantRepository;
import com.atelie.ecommerce.infrastructure.service.media.CloudinaryService;
import com.atelie.ecommerce.application.service.inventory.InventoryService;
import com.atelie.ecommerce.infrastructure.persistence.service.jpa.JpaServiceProviderRepository;
import com.atelie.ecommerce.application.integration.MarketplaceIntegrationFactory;
import com.atelie.ecommerce.application.integration.IMarketplaceAdapter;
import com.atelie.ecommerce.infrastructure.persistence.integration.repository.JpaMarketplaceIntegrationRepository;
import com.atelie.ecommerce.infrastructure.persistence.integration.entity.MarketplaceIntegrationEntity;
import com.atelie.ecommerce.api.config.DynamicConfigService;
import com.atelie.ecommerce.application.service.ai.GeminiIntegrationService;
import com.atelie.ecommerce.infrastructure.persistence.order.JpaOrderItemRepository;
import com.atelie.ecommerce.infrastructure.persistence.cart.JpaCartItemRepository;
import com.atelie.ecommerce.infrastructure.persistence.service.model.ServiceProviderEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.mapper.ProductPersistenceMapper;
import com.atelie.ecommerce.infrastructure.persistence.category.CategoryEntity;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductServiceCoverageTest {

    @Mock private JpaProductRepository productRepository;
    @Mock private JpaCategoryRepository categoryRepository;
    @Mock private JpaProductVariantRepository variantRepository;
    @Mock private GtinGeneratorService gtinGenerator;
    @Mock private JpaServiceProviderRepository providerRepository;
    @Mock private DynamicConfigService configService;
    @Mock private ApplicationEventPublisher eventPublisher;
    @Mock private MarketplaceIntegrationFactory marketplaceFactory;
    @Mock private JpaMarketplaceIntegrationRepository marketplaceRepository;
    @Mock private GeminiIntegrationService geminiIntegrationService;
    @Mock private CloudinaryService cloudinaryService;
    @Mock private InventoryService inventoryService;
    @Mock private JpaOrderItemRepository orderItemRepository;
    @Mock private JpaCartItemRepository cartItemRepository;
    @Mock private ProductPersistenceMapper persistenceMapper;
    @Mock private jakarta.persistence.EntityManager entityManager;

    @InjectMocks
    private ProductService productService;

    private UUID productId;
    private ProductEntity productEntity;

    @BeforeEach
    void setUp() {
        productId = UUID.randomUUID();
        productEntity = new ProductEntity();
        productEntity.setId(productId);
        productEntity.setName("Test Product");
        productEntity.setSlug("test-product");
        productEntity.setMarketplaces(new HashSet<>());
        productEntity.setVariants(new LinkedHashSet<>());
        lenient().when(persistenceMapper.toDomain(any())).thenReturn(Product.builder().id(productId).name("Mocked Product").variants(new ArrayList<>()).build());
        lenient().when(persistenceMapper.toDomainVariant(any())).thenReturn(ProductVariant.builder().build());
        lenient().when(persistenceMapper.toDomainVariants(any())).thenReturn(new ArrayList<>());
    }

    @Test
    @DisplayName("Deve buscar produto por ID e disparar 404")
    void findById_NotFound_ShouldThrowException() {
        when(productRepository.findById(productId)).thenReturn(Optional.empty());
        assertThrows(com.atelie.ecommerce.api.common.exception.NotFoundException.class, () -> productService.findById(productId));
    }

    @Test
    @DisplayName("Deve buscar produto por Slug e disparar 404")
    void findBySlug_NotFound_ShouldThrowException() {
        when(productRepository.findBySlug(any())).thenReturn(Optional.empty());
        assertThrows(com.atelie.ecommerce.api.common.exception.NotFoundException.class, () -> productService.findBySlug("any"));
    }

    @Test
    @DisplayName("Deve salvar produto com variantes e herança")
    void saveProduct_WithVariants_Inheritance() {
        when(productRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(categoryRepository.findById(any())).thenReturn(Optional.of(new CategoryEntity()));
        lenient().when(gtinGenerator.generateInternalEan13()).thenReturn("GTIN");

        ProductVariant v1 = ProductVariant.builder().name("V1").sku("").build();
        Product domain = Product.builder().name("P").categoryId(productId).variants(Collections.singletonList(v1)).build();

        when(persistenceMapper.toDomain(any())).thenReturn(Product.builder().build());
        Product result = productService.saveProduct(domain);
        assertNotNull(result);
        verify(productRepository).save(any());
    }

    @Test
    @DisplayName("Deve lidar com MultipartFile e Cloudinary")
    void saveProduct_WithMultipart() {
        MultipartFile file = mock(MultipartFile.class);
        when(file.isEmpty()).thenReturn(false);
        when(file.getOriginalFilename()).thenReturn("test.jpg");
        when(cloudinaryService.upload(any(MultipartFile.class))).thenReturn("http://url.com");
        when(productRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        
        Product domain = Product.builder().name("P").build();
        productService.saveProduct(domain, new MultipartFile[]{file});
        
        verify(cloudinaryService).upload(file);
    }

    @Test
    @DisplayName("Deve manter mídias apenas nas variantes")
    void saveProduct_MediaShouldStayInVariant() {
        ProductVariantEntity v = new ProductVariantEntity();
        v.setIsMain(true);
        v.setMedia(new LinkedHashSet<>(Collections.singletonList(ProductMediaEntity.builder().url("url").build())));
        productEntity.getVariants().add(v);
        
        when(productRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        Product domain = Product.builder().name("Test Product").variants(new ArrayList<>()).build();
        productService.saveProduct(domain);
        
        verify(productRepository).save(any());
    }

    @Test
    @DisplayName("Deve tratar remoção de marketplaces")
    void updateProduct_MarketplaceRemoval() {
        ServiceProviderEntity provider = new ServiceProviderEntity();
        provider.setCode("MKT");
        productEntity.getMarketplaces().add(provider);
        
        when(productRepository.findByIdWithLock(productId)).thenReturn(Optional.of(productEntity));
        when(productRepository.save(any())).thenReturn(productEntity);
        
        Product update = Product.builder().id(productId).marketplaceIds(Collections.emptyList()).build();
        productService.updateProduct(productId, update);
        
        verify(marketplaceRepository, atLeastOnce()).findAllByProvider("mkt");
    }

    @Test
    @DisplayName("IA: Testar geradores")
    void IA_Generators() {
        Map<String, String> info = new HashMap<>();
        info.put("description", "DESC");
        when(geminiIntegrationService.generateProductInfo(anyString(), any())).thenReturn(info);
        
        assertEquals("DESC", productService.generateDescription("T", "U"));
        assertEquals(info, productService.generateProductInfo("T", "U"));
    }

    @Test
    @DisplayName("Fluxo SKU Duplicado")
    void validateSku_Dupe() {
        // Cenário 1: Duplicado no Payload
        ProductVariant v = ProductVariant.builder().sku("DUPE").build();
        Product domain = Product.builder().name("P").variants(Arrays.asList(v, v)).build();
        assertThrows(com.atelie.ecommerce.api.common.exception.DuplicateResourceException.class, () -> productService.saveProduct(domain));
        
        // Cenário 2: Duplicado no Banco
        when(variantRepository.existsBySku("EXIST")).thenReturn(true);
        Product domain2 = Product.builder().name("P").variants(Collections.singletonList(ProductVariant.builder().sku("EXIST").build())).build();
        assertThrows(com.atelie.ecommerce.api.common.exception.DuplicateResourceException.class, () -> productService.saveProduct(domain2));
    }

    @Test
    @DisplayName("Deve criar variante default se nenhuma for enviada")
    void saveProduct_NoVariants_ShouldCreateDefault() {
        when(productRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        lenient().when(gtinGenerator.generateInternalEan13()).thenReturn("GTIN-DEFAULT");
        
        Product domain = Product.builder().name("Default Product").build();
        productService.saveProduct(domain);
        
        verify(productRepository).save(argThat(p -> p.getVariants() != null && p.getVariants().size() == 1));
    }

    @Test
    @DisplayName("Deve realizar update cirúrgico de variantes")
    void updateProduct_SurgicalUpdate() {
        UUID v1Id = UUID.randomUUID();
        ProductVariantEntity v1 = new ProductVariantEntity();
        v1.setId(v1Id); v1.setSku("V1"); v1.setStockQuantity(10);
        productEntity.getVariants().add(v1);

        when(productRepository.findByIdWithLock(productId)).thenReturn(Optional.of(productEntity));
        when(productRepository.save(any())).thenReturn(productEntity);
        
        ProductVariant uv1 = ProductVariant.builder().id(v1Id).sku("V1").stockQuantity(20).build();
        ProductVariant uv2 = ProductVariant.builder().sku("V2").stockQuantity(5).build();
        
        Product update = Product.builder().id(productId).variants(Arrays.asList(uv1, uv2)).build();
        productService.updateProduct(productId, update);
        
        assertEquals(20, v1.getStockQuantity());
        verify(inventoryService, times(2)).addMovement(any(), any(), anyInt(), anyString(), anyString());
    }

    @Test
    @DisplayName("Deve sincronizar com marketplace se houver adaptação ativa")
    void syncMarketplaces_FullFlow() {
        ServiceProviderEntity provider = new ServiceProviderEntity();
        provider.setCode("SHOPEE");
        productEntity.getMarketplaces().add(provider);
        
        MarketplaceIntegrationEntity integration = new MarketplaceIntegrationEntity();
        integration.setActive(true);
        integration.setProvider("shopee");
        
        when(marketplaceRepository.findAllByProvider("shopee")).thenReturn(Collections.singletonList(integration));
        IMarketplaceAdapter adapter = mock(IMarketplaceAdapter.class);
        when(marketplaceFactory.getAdapter("shopee")).thenReturn(Optional.of(adapter));
        
        when(productRepository.save(any())).thenReturn(productEntity);
        Product domain = Product.builder().name("Test Product").marketplaceIds(Collections.singletonList(UUID.randomUUID())).build();
        productService.saveProduct(domain);
        
        verify(adapter).exportProduct(any(), eq(integration));
    }

    @Test
    @DisplayName("Deve buscar produtos por query")
    void searchProducts_ShouldWork() {
        when(productRepository.fullTextSearch(anyString(), any())).thenReturn(Page.empty());
        when(productRepository.findAll(any(org.springframework.data.jpa.domain.Specification.class), any(Pageable.class))).thenReturn(Page.empty());
        
        productService.searchProducts("search", PageRequest.of(0, 10));
        
        verify(productRepository).fullTextSearch(eq("search"), any());
        verify(productRepository).findAll(any(org.springframework.data.jpa.domain.Specification.class), any(Pageable.class));
    }

    @Test
    @DisplayName("Deve atualizar URL da imagem")
    void updateImageUrl_ShouldSave() {
        when(productRepository.findById(productId)).thenReturn(Optional.of(productEntity));
        productService.updateImageUrl(productId, "http://new-url.com");
        assertEquals("http://new-url.com", productEntity.getImageUrl());
        verify(productRepository).save(productEntity);
    }

    @Test
    @DisplayName("Deve adicionar sufixo em slug duplicado")
    void saveProduct_DuplicateSlugSuffix() {
        when(productRepository.existsBySlug(anyString())).thenReturn(true);
        when(productRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        
        Product domain = Product.builder().name("D").slug("dupe").build();
        productService.saveProduct(domain);
        
        verify(productRepository).save(argThat(p -> p.getSlug().startsWith("dupe-")));
    }

    @Test
    @DisplayName("Deve lidar com mídia de vídeo e múltiplas capas")
    void syncMedia_VideoAndMultiCover() {
        ProductVariantEntity v = new ProductVariantEntity();
        v.getMedia().add(ProductMediaEntity.builder().url("v.mp4").type("VIDEO").variant(v).build());
        v.getMedia().add(ProductMediaEntity.builder().url("i1.jpg").type("IMAGE").variant(v).build());
        v.getMedia().add(ProductMediaEntity.builder().url("i2.jpg").type("IMAGE").isCover(true).variant(v).build());
        v.setProduct(productEntity);
        productEntity.getVariants().add(v);

        when(productRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ProductVariant dv = ProductVariant.builder()
            .name("V1")
            .sku("V1-SKU")
            .media(Arrays.asList(
                com.atelie.ecommerce.domain.catalog.model.ProductMedia.builder().url("v.mp4").type("VIDEO").build(),
                com.atelie.ecommerce.domain.catalog.model.ProductMedia.builder().url("i1.jpg").type("IMAGE").build(),
                com.atelie.ecommerce.domain.catalog.model.ProductMedia.builder().url("i2.jpg").type("IMAGE").isMain(true).build()
            ))
            .build();

        Product domain = Product.builder()
            .name("Test Product")
            .variants(Collections.singletonList(dv))
            .build();
        productService.saveProduct(domain);
        
        ArgumentCaptor<ProductEntity> captor = ArgumentCaptor.forClass(ProductEntity.class);
        verify(productRepository).save(captor.capture());
        
        ProductEntity saved = captor.getValue();
        ProductVariantEntity savedV = saved.getVariants().iterator().next();
        
        assertTrue(savedV.getMedia().stream().anyMatch(m -> m.getUrl().equals("v.mp4") && m.getType().equals("VIDEO")), 
            "Deveria ter classificado v.mp4 como VIDEO");
        assertEquals(1, savedV.getMedia().stream().filter(m -> Boolean.TRUE.equals(m.getIsCover())).count(),
            "Deveria ter exatamente 1 capa");
    }

    @Test
    @DisplayName("Deve testar fallbacks de syncImagesFromVariants")
    void syncImagesFromVariants_Fallbacks() {
        productEntity.getVariants().clear();
        UUID v1Id = UUID.randomUUID();
        UUID v2Id = UUID.randomUUID();
        
        ProductVariant dv1 = ProductVariant.builder().id(v1Id).name("v1_inative").active(false).isMain(false).build();
        ProductVariant dv2 = ProductVariant.builder().id(v2Id).name("v2").active(true).isMain(false).build();

        Product domain = Product.builder()
            .name("Test Product")
            .variants(Arrays.asList(dv1, dv2))
            .build();
        domain.setParentVariantId(null); // Force service to re-calculate fallback
        when(persistenceMapper.toDomain(any())).thenAnswer(inv -> {
            ProductEntity entity = inv.getArgument(0);
            return Product.builder()
                .id(entity.getId())
                .parentVariantId(entity.getParentVariantId())
                .variants(entity.getVariants().stream()
                    .map(ve -> ProductVariant.builder().id(ve.getId()).name(ve.getName()).build())
                    .collect(java.util.stream.Collectors.toList()))
                .build();
        });

        Product saved = productService.saveProduct(domain);
        
        ProductVariant mainVariant = saved.getVariants().stream()
                .filter(v -> v.getId().equals(saved.getParentVariantId()))
                .findFirst()
                .orElseThrow();
        
        assertEquals("v2", mainVariant.getName(), "Deveria ter selecionado v2 como pai pois v1 está inativa");
        assertNotEquals(v1Id, saved.getParentVariantId(), "Não deve usar o ID v1Id (inativa)");
    }

    @Test
    @DisplayName("Deve silenciar erros de marketplace no walkthrough")
    void syncMarketplaces_ErrorSilencing() {
        ServiceProviderEntity provider = new ServiceProviderEntity();
        provider.setCode("ERR");
        productEntity.getMarketplaces().add(provider);
        when(marketplaceRepository.findAllByProvider("err")).thenThrow(new RuntimeException("DB ERR"));
        
        when(productRepository.save(any())).thenReturn(productEntity);
        Product domain = Product.builder().name("Test Product").build();
        assertDoesNotThrow(() -> productService.saveProduct(domain));
    }

    @Test
    @DisplayName("Deve realizar hard delete do produto")
    void deleteProduct_ShouldHardDelete() {
        when(productRepository.findById(productId)).thenReturn(Optional.of(productEntity));
        productService.deleteProduct(productId);
        verify(productRepository).delete(productEntity);
    }

    @Test
    @DisplayName("Deve alternar estado ativo")
    void toggleProductActive_ShouldToggle() {
        productEntity.setActive(true);
        when(productRepository.findById(productId)).thenReturn(Optional.of(productEntity));
        productService.toggleProductActive(productId);
        assertFalse(productEntity.getActive());
        productService.toggleProductActive(productId);
        assertTrue(productEntity.getActive());
    }

    @Test
    @DisplayName("Deve alternar alertas")
    void toggleAlert_ShouldToggle() {
        productEntity.setAlertEnabled(false);
        when(productRepository.findById(productId)).thenReturn(Optional.of(productEntity));
        productService.toggleAlert(productId);
        assertTrue(productEntity.getAlertEnabled());
    }

    @Test
    @DisplayName("Deve listar produtos ativos com filtros (Todas as branches)")
    void getAllActiveProducts_AllBranches() {
        Pageable p = PageRequest.of(0, 10);
        UUID catId = UUID.randomUUID();
        String mkt = "site";
        
        when(productRepository.findByMarketplaces_CodeAndCategory_IdAndActiveTrue(anyString(), any(UUID.class), any(Pageable.class))).thenReturn(Page.empty());
        when(productRepository.findByCategory_Id(any(UUID.class), any(Pageable.class))).thenReturn(Page.empty());
        when(productRepository.findByMarketplaces_CodeAndActiveTrue(anyString(), any())).thenReturn(Page.empty());
        when(productRepository.findByActiveTrue(any())).thenReturn(Page.empty());
        
        productService.getAllActiveProducts(catId, mkt, p);
        productService.getAllActiveProducts(catId, null, p);
        productService.getAllActiveProducts(null, mkt, p);
        productService.getAllActiveProducts(null, null, p);
        
        verify(productRepository).findByMarketplaces_CodeAndActiveTrue(eq(mkt), eq(p));
        verify(productRepository).findByActiveTrue(eq(p));
    }

    @Test
    @DisplayName("Deve disparar 404 no update se produto não existir")
    void updateProduct_NotFound_ShouldThrow() {
        when(productRepository.findByIdWithLock(productId)).thenReturn(Optional.empty());
        Product update = Product.builder().id(productId).build();
        assertThrows(com.atelie.ecommerce.api.common.exception.NotFoundException.class, () -> productService.updateProduct(productId, update));
    }

    @Test
    @DisplayName("Deve disparar DuplicateResourceException se SKU já existir")
    void saveProduct_DuplicateSKU_ShouldThrow() {
        when(variantRepository.existsBySku("EXIST")).thenReturn(true);
        
        ProductVariant v1 = ProductVariant.builder()
            .sku("EXIST")
            .build();
            
        Product domain = Product.builder()
            .name("P")
            .variants(Collections.singletonList(v1))
            .build();
        
        assertThrows(com.atelie.ecommerce.api.common.exception.DuplicateResourceException.class, 
            () -> productService.saveProduct(domain));
    }

    @Test
    @DisplayName("Deve redirecionar para getAllActiveProducts se busca vazia")
    void searchProducts_EmptyQuery_ShouldRedirect() {
        Pageable p = PageRequest.of(0, 10);
        when(productRepository.findByActiveTrue(p)).thenReturn(Page.empty());
        
        productService.searchProducts("", p);
        productService.searchProducts(null, p);
        
        verify(productRepository, times(2)).findByActiveTrue(eq(p));
    }

    @Test
    @DisplayName("Deve lidar com categoryId nulo e mudança de categoria")
    void updateProduct_CategoryChanges() {
        when(productRepository.findByIdWithLock(productId)).thenReturn(Optional.of(productEntity));
        when(productRepository.save(any())).thenReturn(productEntity);
        
        // Nula
        productService.updateProduct(productId, Product.builder().id(productId).categoryId(null).build());
        assertNull(productEntity.getCategory());
        
        // Nova
        UUID newCatId = UUID.randomUUID();
        CategoryEntity newCat = new CategoryEntity();
        when(categoryRepository.findById(newCatId)).thenReturn(Optional.of(newCat));
        productService.updateProduct(productId, Product.builder().id(productId).categoryId(newCatId).build());
        assertEquals(newCat, productEntity.getCategory());
    }
}

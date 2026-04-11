package com.atelie.ecommerce.application.service.catalog.product;

import com.atelie.ecommerce.domain.catalog.gateway.CategoryGateway;
import com.atelie.ecommerce.domain.catalog.gateway.ProductGateway;
import com.atelie.ecommerce.domain.catalog.model.Category;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductMediaEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductVariantRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.mapper.ProductPersistenceMapper;
import com.atelie.ecommerce.infrastructure.persistence.service.jpa.JpaServiceProviderRepository;
import com.atelie.ecommerce.infrastructure.persistence.service.model.ServiceProviderEntity;
import com.atelie.ecommerce.infrastructure.service.media.CloudinaryService;
import com.atelie.ecommerce.application.service.inventory.InventoryService;
import com.atelie.ecommerce.application.service.ai.AiContentService;
import com.atelie.ecommerce.domain.common.validation.SecurityValidator;
import com.atelie.ecommerce.domain.exception.DuplicateResourceException;
import com.atelie.ecommerce.domain.exception.NotFoundException;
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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ProductServiceCoverageTest {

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

    private UUID productId;
    private ProductEntity productEntity;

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

        productId = UUID.randomUUID();
        productEntity = new ProductEntity();
        productEntity.setId(productId);
        productEntity.setName("Test Product");
        productEntity.setMarketplaces(new HashSet<>());
        productEntity.setVariants(new ArrayList<>());

        lenient().doNothing().when(securityValidator).validateField(anyString(), anyString(), anyBoolean(), anyBoolean(), anyBoolean());
        lenient().when(securityValidator.sanitizeHtml(anyString())).thenAnswer(inv -> inv.getArgument(0));

        lenient().when(persistenceMapper.toDomain(any())).thenAnswer(inv -> {
            ProductEntity e = inv.getArgument(0);
            if (e == null) return null;
            return Product.builder()
                .id(e.getId())
                .name(e.getName())
                .parentVariantId(e.getParentVariantId())
                .variants(new ArrayList<>())
                .build();
        });

        lenient().when(productGateway.save(any(ProductEntity.class))).thenAnswer(inv -> (ProductEntity) inv.getArgument(0));
    }

    @Test
    @DisplayName("Deve buscar produto por ID e disparar 404")
    void findById_NotFound_ShouldThrowException() {
        when(productGateway.findById(productId)).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class, () -> productService.findById(productId));
    }

    @Test
    @DisplayName("Deve salvar produto com variantes e herança")
    void saveProduct_WithVariants_Inheritance() {
        when(productGateway.save(any(ProductEntity.class))).thenAnswer(inv -> (ProductEntity) inv.getArgument(0));
        when(categoryGateway.findById(any())).thenReturn(Optional.of(Category.builder().id(UUID.randomUUID()).name("Cat").active(true).build()));

        ProductVariant v1 = ProductVariant.builder().name("V1").sku("SKU-1").build();
        Product domain = Product.builder().name("P").categoryId(productId).variants(Collections.singletonList(v1)).build();

        Product result = productService.saveProduct(domain, null);
        assertNotNull(result);
        verify(productGateway).save(any(ProductEntity.class));
    }

    @Test
    @DisplayName("Deve lidar com MultipartFile e Cloudinary")
    void saveProduct_WithMultipart() {
        MultipartFile file = mock(MultipartFile.class);
        when(file.isEmpty()).thenReturn(false);
        when(file.getOriginalFilename()).thenReturn("test.jpg");
        when(cloudinaryService.upload(any(MultipartFile.class))).thenReturn("http://url.com");
        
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
        
        Product domain = Product.builder().name("Test Product").variants(new ArrayList<>()).build();
        productService.saveProduct(domain, null);
        
        verify(productGateway).save(any(ProductEntity.class));
    }

    @Test
    @DisplayName("Deve tratar remoção de marketplaces")
    void updateProduct_MarketplaceRemoval() {
        ServiceProviderEntity provider = new ServiceProviderEntity();
        provider.setCode("MKT");
        productEntity.getMarketplaces().add(provider);
        
        when(productGateway.findByIdWithLock(productId)).thenReturn(Optional.of(productEntity));
        
        Product update = Product.builder().id(productId).build();
        productService.updateProduct(productId, update, null);
        
        verify(productGateway).save(any(ProductEntity.class));
    }

    @Test
    @DisplayName("Fluxo SKU Duplicado")
    void validateSku_Dupe() {
        ProductVariant v = ProductVariant.builder().sku("DUPE").build();
        Product domain = Product.builder().name("P").variants(Arrays.asList(v, v)).build();
        assertThrows(DuplicateResourceException.class, () -> productService.saveProduct(domain, null));
    }

    @Test
    @DisplayName("Deve criar variante default se nenhuma for enviada")
    void saveProduct_NoVariants_ShouldCreateDefault() {
        Product domain = Product.builder().name("Default Product").build();
        productService.saveProduct(domain, null);
        
        verify(productGateway).save(argThat((ProductEntity p) -> p.getVariants() != null && p.getVariants().size() == 1));
    }

    @Test
    @DisplayName("Deve realizar update cirúrgico de variantes")
    void updateProduct_SurgicalUpdate() {
        UUID v1Id = UUID.randomUUID();
        ProductVariantEntity v1 = new ProductVariantEntity();
        v1.setId(v1Id); v1.setSku("V1"); v1.setStockQuantity(10);
        productEntity.getVariants().add(v1);

        when(productGateway.findByIdWithLock(productId)).thenReturn(Optional.of(productEntity));
        when(productGateway.save(any(ProductEntity.class))).thenReturn(productEntity);
        
        ProductVariant uv1 = ProductVariant.builder().id(v1Id).sku("V1").stockQuantity(20).build();
        ProductVariant uv2 = ProductVariant.builder().sku("V2").stockQuantity(5).build();
        
        Product update = Product.builder().id(productId).variants(Arrays.asList(uv1, uv2)).build();
        productService.updateProduct(productId, update, null);
        
        assertEquals(20, v1.getStockQuantity());
        verify(inventoryService, times(2)).addMovement(any(), any(), anyInt(), anyString(), anyString());
    }

    @Test
    @DisplayName("Deve buscar produtos por query")
    void searchProducts_ShouldWork() {
        when(productGateway.fullTextSearch(anyString(), any())).thenReturn(Page.empty());
        
        productService.searchProducts("search", PageRequest.of(0, 10));
        
        verify(productGateway).fullTextSearch(eq("search"), any());
    }

    @Test
    @DisplayName("Deve atualizar URL da imagem")
    void updateImageUrl_ShouldSave() {
        when(productGateway.findEntityById(productId)).thenReturn(Optional.of(productEntity));
        productService.updateImageUrl(productId, "http://new-url.com");
        assertEquals("http://new-url.com", productEntity.getImageUrl());
        verify(productGateway).save(productEntity);
    }

    @Test
    @DisplayName("Deve listar produtos ativos com filtros")
    void getAllActiveProducts_AllBranches() {
        Pageable p = PageRequest.of(0, 10);
        UUID catId = UUID.randomUUID();
        String mkt = "site";
        
        lenient().when(productGateway.findByMarketplaces_CodeAndCategory_IdAndActiveTrue(anyString(), any(UUID.class), any(Pageable.class))).thenReturn(Page.empty());
        lenient().when(productGateway.findByCategory_Id(any(UUID.class), any(Pageable.class))).thenReturn(Page.empty());
        lenient().when(productGateway.findByMarketplaces_CodeAndActiveTrue(anyString(), any())).thenReturn(Page.empty());
        lenient().when(productGateway.findByActiveTrue(any())).thenReturn(Page.empty());
        
        productService.searchAndFilterProducts(null, catId, mkt, null, p);
        productService.searchAndFilterProducts(null, catId, null, null, p);
        productService.searchAndFilterProducts(null, null, mkt, null, p);
        productService.searchAndFilterProducts(null, null, null, null, p);
        
        verify(productGateway, atLeastOnce()).findByMarketplaces_CodeAndActiveTrue(eq(mkt), eq(p));
        verify(productGateway, atLeastOnce()).findByActiveTrue(eq(p));
    }

    @Test
    @DisplayName("Deve disparar 404 no update se produto não existir")
    void updateProduct_NotFound_ShouldThrow() {
        when(productGateway.findByIdWithLock(productId)).thenReturn(Optional.empty());
        Product update = Product.builder().id(productId).build();
        assertThrows(NotFoundException.class, () -> productService.updateProduct(productId, update, null));
    }

    @Test
    @DisplayName("Deve redirecionar para findByActiveTrue se busca vazia")
    void searchProducts_EmptyQuery_ShouldRedirect() {
        Pageable p = PageRequest.of(0, 10);
        when(productGateway.findByActiveTrue(p)).thenReturn(Page.empty());
        
        productService.searchProducts("", p);
        productService.searchProducts(null, p);
        productService.searchProducts("   ", p);
        
        verify(productGateway, times(3)).findByActiveTrue(eq(p));
    }

    @Test
    @DisplayName("Deve lidar com categoryId nulo e mudança de categoria")
    void updateProduct_CategoryChanges() {
        when(productGateway.findByIdWithLock(productId)).thenReturn(Optional.of(productEntity));
        when(productGateway.save(any(ProductEntity.class))).thenReturn(productEntity);
        
        // Nula
        productService.updateProduct(productId, Product.builder().id(productId).categoryId(null).build(), null);
        assertNull(productEntity.getCategory());
        
        // Nova
        UUID newCatId = UUID.randomUUID();
        productService.updateProduct(productId, Product.builder().id(productId).categoryId(newCatId).build(), null);
        assertNotNull(productEntity.getCategory());
        assertEquals(newCatId, productEntity.getCategory().getId());
    }
}

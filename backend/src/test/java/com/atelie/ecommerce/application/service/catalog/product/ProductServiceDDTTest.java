package com.atelie.ecommerce.application.service.catalog.product;

import com.atelie.ecommerce.domain.catalog.gateway.CategoryGateway;
import com.atelie.ecommerce.domain.catalog.gateway.ProductGateway;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
import com.atelie.ecommerce.domain.exception.InvalidEntityException;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.inventory.MovementType;
import com.atelie.ecommerce.application.service.inventory.InventoryService;
import com.atelie.ecommerce.infrastructure.persistence.product.mapper.ProductPersistenceMapper;
import com.atelie.ecommerce.application.service.ai.AiContentService;
import com.atelie.ecommerce.infrastructure.service.media.CloudinaryService;
import com.atelie.ecommerce.domain.catalog.model.Category;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductServiceDDTTest {

    @Mock
    private ProductGateway productGateway;

    @Mock
    private CategoryGateway categoryGateway;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @Mock
    private InventoryService inventoryService;

    @Mock
    private ProductPersistenceMapper persistenceMapper;

    @Mock
    private CloudinaryService cloudinaryService;

    @Mock
    private AiContentService aiService;

    @Mock
    private EntityManager entityManager;

    @InjectMocks
    private ProductService productService;

    private final UUID productId = UUID.randomUUID();
    private final UUID categoryId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
    }

    record ServiceScenario(
        String id,
        String description,
        String name,
        String prodDescription,
        UUID categoryId,
        boolean shouldFail,
        String expectedError,
        String searchField // query, category, marketplace, stock
    ) {}

    static Stream<ServiceScenario> productServiceScenarios() {
        return Stream.of(
            // Caminhos Felizes (CF)
            new ServiceScenario("S01", "[CF] Criação de produto válida", "Produto Teste", "Descrição Válida", UUID.randomUUID(), false, null, null),
            new ServiceScenario("S02", "[CF] Busca por query", null, null, null, false, null, "query"),
            new ServiceScenario("S03", "[CF] Busca por categoria", null, null, UUID.randomUUID(), false, null, "category"),
            new ServiceScenario("S04", "[CF] Busca por marketplace", null, null, null, false, null, "marketplace"),
            new ServiceScenario("S05", "[CF] Busca combinada categoria e marketplace", null, null, UUID.randomUUID(), false, null, "combined"),
            
            // Segurança (SI)
            new ServiceScenario("S06", "[SI] XSS no Nome do Produto", "<script>alert(1)</script>", "Desc", null, true, "XSS detectado", null),
            new ServiceScenario("S07", "[SI] SQL Injection na Descrição", "Nome", "'; DROP TABLE products; --", null, true, "SQL Injection detectado", null),
            new ServiceScenario("S08", "[SI] XSS na Descrição", "Nome", "<iframe src='malicious.com'></iframe>", null, true, "XSS detectado", null),
            
            // Falhas de Negócio (FN)
            new ServiceScenario("S09", "[FN] Produto não encontrado ao atualizar", null, null, null, true, "não encontrado", "update_missing"),
            
            // Novos Cenários para Cobertura (COB)
            new ServiceScenario("S10", "[COB] Geração automática de SKU", "Produto SKU", "Desc", null, false, null, "auto_sku"),
            new ServiceScenario("S11", "[COB] Fallback de nome da variante", "Produto Nome", "Desc", null, false, null, "fallback_name"),
            new ServiceScenario("S12", "[COB] Criação de variante padrão", "Produto Default", "Desc", null, false, null, "default_variant"),
            new ServiceScenario("S13", "[SI] Injeção em dados de variante (GTIN)", "Produto", "Desc", null, true, "GTIN contém caracteres inválidos", "variant_security")
        );
    }

    @ParameterizedTest
    @MethodSource("productServiceScenarios")
    @DisplayName("DDT: ProductService Operations")
    void productService_DDT(ServiceScenario scenario) {
        try {
            if (scenario.id().equals("S01")) {
                testCreation(scenario);
            } else if (scenario.id().startsWith("S02") || scenario.id().startsWith("S03") || 
                       scenario.id().startsWith("S04") || scenario.id().startsWith("S05")) {
                testSearch(scenario);
            } else if (scenario.id().startsWith("S06") || scenario.id().startsWith("S07") || scenario.id().startsWith("S08")) {
                testSecurity(scenario);
            } else if (scenario.id().equals("S09")) {
                testUpdateMissing(scenario);
            } else if (scenario.id().equals("S10")) {
                testAutoSku(scenario);
            } else if (scenario.id().equals("S11")) {
                testFallbackName(scenario);
            } else if (scenario.id().equals("S12")) {
                testDefaultVariant(scenario);
            } else if (scenario.id().equals("S13")) {
                testVariantSecurity(scenario);
            }

            if (scenario.shouldFail()) {
                fail("Deveria ter falhado: " + scenario.description());
            }
        } catch (Exception e) {
            if (!scenario.shouldFail()) {
                fail("Não deveria ter falhado: " + scenario.description() + " -> " + e.getClass().getSimpleName() + ": " + e.getMessage());
            }
            if (scenario.expectedError() != null) {
                assertTrue(e.getMessage().toLowerCase().contains(scenario.expectedError().toLowerCase()), 
                    "Erro inesperado: " + e.getMessage() + " (Esperado conter: " + scenario.expectedError() + ")");
            }
        }
    }

    private void testCreation(ServiceScenario scenario) {
        Category domCat = Category.builder()
            .id(scenario.categoryId())
            .name("Cat Test")
            .build();
            
        when(categoryGateway.findById(any())).thenReturn(Optional.of(domCat));
        
        Product productRequest = Product.builder()
            .name(scenario.name())
            .description(scenario.prodDescription())
            .categoryId(scenario.categoryId())
            .variants(List.of(ProductVariant.builder().sku("SKU-1").price(BigDecimal.TEN).build()))
            .build();
            
        ProductEntity entity = new ProductEntity();
        entity.setId(UUID.randomUUID());
        
        when(productGateway.save(any(ProductEntity.class))).thenReturn(entity);

        productService.saveProduct(productRequest, null);
    }

    private void testAutoSku(ServiceScenario scenario) {
        Product productRequest = Product.builder()
            .name(scenario.name())
            .variants(List.of(ProductVariant.builder().sku("").price(BigDecimal.TEN).build())) // SKU vazio
            .build();
            
        ProductEntity entity = new ProductEntity();
        entity.setId(UUID.randomUUID());
        when(productGateway.save(any(ProductEntity.class))).thenReturn(entity);

        productService.saveProduct(productRequest, null);
    }

    private void testFallbackName(ServiceScenario scenario) {
        Product productRequest = Product.builder()
            .name(scenario.name())
            .variants(List.of(ProductVariant.builder().sku("SKU-2").name("").price(BigDecimal.TEN).build())) // Nome vazio
            .build();
            
        ProductEntity entity = new ProductEntity();
        entity.setId(UUID.randomUUID());
        when(productGateway.save(any(ProductEntity.class))).thenReturn(entity);

        productService.saveProduct(productRequest, null);
    }

    private void testDefaultVariant(ServiceScenario scenario) {
        Product productRequest = Product.builder()
            .name(scenario.name())
            .variants(Collections.emptyList()) // Sem variantes
            .build();
            
        ProductEntity entity = new ProductEntity();
        entity.setId(UUID.randomUUID());
        when(productGateway.save(any(ProductEntity.class))).thenReturn(entity);

        productService.saveProduct(productRequest, null);
    }

    private void testVariantSecurity(ServiceScenario scenario) {
        Product productRequest = Product.builder()
            .name(scenario.name())
            .variants(List.of(ProductVariant.builder()
                .sku("SKU-OK")
                .gtin("'; DROP TABLE--") // Malicioso
                .price(BigDecimal.TEN)
                .build()))
            .build();
            
        productService.saveProduct(productRequest, null);
    }

    private void testSecurity(ServiceScenario scenario) {
        Product productRequest = Product.builder()
            .name(scenario.name())
            .description(scenario.prodDescription())
            .build();
            
        productService.saveProduct(productRequest, null);
    }

    private void testSearch(ServiceScenario scenario) {
        Pageable pageable = PageRequest.of(0, 10);
        Page<Product> page = new PageImpl<>(Collections.emptyList());

        if ("query".equals(scenario.searchField())) {
            when(productGateway.fullTextSearch(eq("teste"), any())).thenReturn(page);
            productService.searchAndFilterProducts("teste", null, null, null, pageable);
            verify(productGateway).fullTextSearch(eq("teste"), any());
        } else if ("category".equals(scenario.searchField())) {
            when(productGateway.findByCategory_Id(eq(scenario.categoryId()), any())).thenReturn(page);
            productService.searchAndFilterProducts(null, scenario.categoryId(), null, null, pageable);
            verify(productGateway).findByCategory_Id(eq(scenario.categoryId()), any());
        } else if ("marketplace".equals(scenario.searchField())) {
            when(productGateway.findByMarketplaces_CodeAndActiveTrue(eq("ML"), any())).thenReturn(page);
            productService.searchAndFilterProducts(null, null, "ML", null, pageable);
            verify(productGateway).findByMarketplaces_CodeAndActiveTrue(eq("ML"), any());
        } else if ("combined".equals(scenario.searchField())) {
            when(productGateway.findByMarketplaces_CodeAndCategory_IdAndActiveTrue(eq("ML"), eq(scenario.categoryId()), any())).thenReturn(page);
            productService.searchAndFilterProducts(null, scenario.categoryId(), "ML", null, pageable);
            verify(productGateway).findByMarketplaces_CodeAndCategory_IdAndActiveTrue(eq("ML"), eq(scenario.categoryId()), any());
        }
    }

    private void testUpdateMissing(ServiceScenario scenario) {
        UUID randomId = UUID.randomUUID();
        when(productGateway.findByIdWithLock(randomId)).thenReturn(Optional.empty());
        
        productService.updateProduct(randomId, Product.builder().build(), null);
    }
}

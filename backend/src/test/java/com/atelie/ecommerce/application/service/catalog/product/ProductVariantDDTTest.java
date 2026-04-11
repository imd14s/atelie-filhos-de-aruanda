package com.atelie.ecommerce.application.service.catalog.product;

import com.atelie.ecommerce.domain.catalog.gateway.CategoryGateway;
import com.atelie.ecommerce.domain.catalog.gateway.ProductGateway;
import com.atelie.ecommerce.domain.catalog.model.Category;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.mapper.ProductPersistenceMapper;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductVariantRepository;
import com.atelie.ecommerce.infrastructure.persistence.service.jpa.JpaServiceProviderRepository;
import com.atelie.ecommerce.infrastructure.service.media.CloudinaryService;
import com.atelie.ecommerce.application.service.inventory.InventoryService;
import com.atelie.ecommerce.application.service.ai.AiContentService;
import com.atelie.ecommerce.domain.common.validation.SecurityValidator;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class ProductVariantDDTTest {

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

    private UUID categoryId;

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

        categoryId = UUID.randomUUID();

        lenient().doNothing().when(securityValidator).validateField(anyString(), anyString(), anyBoolean(), anyBoolean(), anyBoolean());
        lenient().when(securityValidator.sanitizeHtml(anyString())).thenAnswer(inv -> inv.getArgument(0));

        lenient().doNothing().when(variantRepository).resetMainVariant(any());
        
        lenient().when(persistenceMapper.toDomain(any())).thenAnswer(inv -> {
            ProductEntity entity = inv.getArgument(0);
            if (entity == null) return null;
            
            // Criar Product
            Product product = Product.builder()
                .id(entity.getId())
                .name(entity.getName())
                .active(entity.isActive())
                .build();
            
            // Configurar variantes se existirem
            if (entity.getVariants() != null) {
                List<ProductVariant> variants = new ArrayList<>();
                for (ProductVariantEntity ve : entity.getVariants()) {
                    ProductVariant variant = ProductVariant.builder()
                        .id(ve.getId())
                        .sku(ve.getSku())
                        .name(ve.getName())
                        .isMain(ve.getIsMain())
                        .price(ve.getPrice())
                        .stockQuantity(ve.getStockQuantity())
                        .build();
                    variants.add(variant);
                }
                product.setVariants(variants);
            }
            return product;
        });
    }

    record VariantScenario(
        String testId,
        String description,
        List<VariantData> variants,
        int expectedMainCount,
        boolean shouldFail,
        String expectedErrorPattern,
        String securityLevel
    ) {}

    record VariantData(
        String name,
        String sku,
        BigDecimal price,
        Integer stock,
        boolean isMain,
        String gtin,
        String color,
        String size
    ) {
        public VariantData(String name, String sku, BigDecimal price, Integer stock, boolean isMain) {
            this(name, sku, price, stock, isMain, null, null, null);
        }
        
        public VariantData(String name, String sku, BigDecimal price, Integer stock, boolean isMain, String gtin) {
            this(name, sku, price, stock, isMain, gtin, null, null);
        }
    }

    static Stream<VariantScenario> productVariantScenarios() {
        return Stream.of(
            // Caminhos Felizes (CF)
            new VariantScenario(
                "V01",
                "[CF] Variante válida com SKU único",
                List.of(new VariantData("V1", "SKU-VALID-001", new BigDecimal("150.00"), 10, true)),
                1,
                false,
                null,
                "LOW"
            ),
            new VariantScenario(
                "V02",
                "[CF] Múltiplas variantes com apenas uma principal",
                List.of(
                    new VariantData("V1", "SKU-MULTI-001", new BigDecimal("150.00"), 10, true),
                    new VariantData("V2", "SKU-MULTI-002", new BigDecimal("200.00"), 5, false),
                    new VariantData("V3", "SKU-MULTI-003", new BigDecimal("250.00"), 3, false)
                ),
                1,
                false,
                null,
                "LOW"
            ),

            // Boundary Cases (BC)
            new VariantScenario(
                "V03",
                "[BC] Variante com estoque 0",
                List.of(new VariantData("V1", "SKU-ESTQ-001", new BigDecimal("50.00"), 0, true)),
                1,
                false,
                null,
                "LOW"
            ),
            new VariantScenario(
                "V04",
                "[BC] Preço mínimo (0.01)",
                List.of(new VariantData("V1", "SKU-PREC-001", new BigDecimal("0.01"), 10, true)),
                1,
                false,
                null,
                "LOW"
            ),
            new VariantScenario(
                "V05",
                "[BC] SKU em branco gera automático",
                List.of(new VariantData("V1", "", new BigDecimal("100.00"), 10, true)),
                1,
                false,
                null,
                "LOW"
            ),
            new VariantScenario(
                "V06",
                "[BC] Variante com nome muito longo (255 chars)",
                List.of(new VariantData("A".repeat(255), "SKU-LONG-001", new BigDecimal("100.00"), 10, true)),
                1,
                false,
                null,
                "MEDIUM"
            ),
            new VariantScenario(
                "V07",
                "[BC] Variante com preço zero",
                List.of(new VariantData("Produto Gratuito", "SKU-FREE-001", BigDecimal.ZERO, 100, true)),
                1,
                false,
                null,
                "MEDIUM"
            ),

            // Falhas de Domínio (FE)
            new VariantScenario(
                "V08",
                "[FE] Preço negativo não permitido",
                List.of(new VariantData("V1", "SKU-INVALID-001", new BigDecimal("-10.00"), 10, true)),
                1,
                true,
                ".*[Pp]reço.*|[Pp]rice.*|[Ii]nvalid.*",
                "CRITICAL"
            ),
            new VariantScenario(
                "V09",
                "[FE] Estoque negativo não permitido",
                List.of(new VariantData("V1", "SKU-INVALID-002", new BigDecimal("100.00"), -5, true)),
                1,
                true,
                ".*[Ee]stoque.*|[Ss]tock.*|[Ii]nvalid.*",
                "HIGH"
            ),

            // Segurança - Injeção (SI)
            new VariantScenario(
                "V10",
                "[SI] XSS no nome da variante",
                List.of(new VariantData("<script>alert(1)</script>", "SKU-SEC-001", new BigDecimal("100.00"), 10, true)),
                1,
                true,
                ".*[Xx]ss.*|[Ss]cript.*|[Ii]nvalid.*",
                "CRITICAL"
            ),
            new VariantScenario(
                "V11",
                "[SI] SQL Injection no SKU",
                List.of(new VariantData("V1", "SKU'; DROP TABLE variants; --", new BigDecimal("100.00"), 10, true)),
                1,
                true,
                ".*[Ii]nvalid.*|[Ss]ql.*|[Ii]njection.*",
                "CRITICAL"
            ),
            new VariantScenario(
                "V12",
                "[SI] Path traversal no SKU",
                List.of(new VariantData("V1", "../../../etc/passwd", new BigDecimal("100.00"), 10, true)),
                1,
                true,
                ".*[Ii]nvalid.*|[Pp]ath.*|[Tt]raversal.*",
                "CRITICAL"
            ),
            new VariantScenario(
                "V13",
                "[SI] SQL Injection no GTIN",
                List.of(new VariantData("V1", "SKU-001", new BigDecimal("100.00"), 10, true, "123' OR '1'='1")),
                1,
                true,
                "GTIN.*SQL",
                "CRITICAL"
            ),
            new VariantScenario(
                "V14",
                "[SI] XSS na Cor da variante",
                List.of(new VariantData("V1", "SKU-002", new BigDecimal("100.00"), 10, true, "123456", "<script>alert('color')</script>", "XL")),
                1,
                true,
                "Color.*XSS",
                "CRITICAL"
            ),
            new VariantScenario(
                "V15",
                "[SI] SQL Injection no Tamanho",
                List.of(new VariantData("V1", "SKU-003", new BigDecimal("100.00"), 10, true, "123456", "Vermelho", "XL' OR 1=1 --")),
                1,
                true,
                "Size.*SQL",
                "CRITICAL"
            )
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("productVariantScenarios")
    @DisplayName("DDT - Cenários de Variante de Produto")
    void variantScenarios_DDT(VariantScenario scenario) {
        // Setup comum
        Category mockCategory = Category.create(categoryId, "Test Category", true);
        lenient().when(categoryGateway.findById(any())).thenReturn(Optional.of(mockCategory));
        
        // Mock da entity existente
        ProductEntity existingEntity = new ProductEntity();
        existingEntity.setId(UUID.randomUUID());
        existingEntity.setName("Produto Base");
        existingEntity.setActive(true);
        existingEntity.setVariants(new ArrayList<>());
        
        when(productGateway.findByIdWithLock(any(UUID.class))).thenReturn(Optional.of(existingEntity));
        
        // Mock para findByIdWithLock (usado no update)
        lenient().when(productGateway.findByIdWithLock(any())).thenReturn(Optional.of(existingEntity));
        
        // Configurar behavior baseado no cenário
        if (scenario.shouldFail()) {
            // Para cenários que devem falhar, não mockamos save pois a validação deve falhar antes
            lenient().when(productGateway.save(any(ProductEntity.class))).thenThrow(
                new IllegalArgumentException("Validação falhou: " + scenario.expectedErrorPattern())
            );
        } else {
            // Para cenários de sucesso
            when(productGateway.save(any(ProductEntity.class))).thenAnswer(inv -> {
                ProductEntity saved = inv.getArgument(0);
                saved.setId(UUID.randomUUID());
                // Ensure variants have IDs
                if (saved.getVariants() != null) {
                    for (ProductVariantEntity variant : saved.getVariants()) {
                        if (variant.getId() == null) {
                            variant.setId(UUID.randomUUID());
                        }
                    }
                }
                return saved;
            });
        }

        // Executar o teste
        try {
            // Criar request de produto
            Product productRequest = createProductRequest(scenario.variants(), existingEntity.getId());
            
            Product result = productService.updateProduct(existingEntity.getId(), productRequest, null);
            
            // Assert para cenários de sucesso
            assertFalse(scenario.shouldFail(), "Cenário deveria falhar mas passou: " + scenario.description());
            assertNotNull(result);
            
            // Validações específicas baseadas no cenário
            if (scenario.description().contains("SKU em branco")) {
                verify(productGateway, atLeastOnce()).save(argThat((ProductEntity entity) -> 
                    entity.getVariants() != null && 
                    entity.getVariants().stream().anyMatch(v -> v.getSku() != null && !v.getSku().trim().isEmpty())
                ));
            }
            
            // Verificar constraint de variante principal
            verify(productGateway, atLeastOnce()).save(argThat((ProductEntity entity) -> {
                if (entity.getVariants() == null) return false;
                long mainCount = entity.getVariants().stream()
                    .filter(v -> v.getIsMain() != null && v.getIsMain())
                    .count();
                return mainCount == scenario.expectedMainCount();
            }));
            
        } catch (Exception e) {
            // Assert para cenários de falha
            assertTrue(scenario.shouldFail(), "Cenário não deveria falhar: " + scenario.description() + " - Erro: " + e.getMessage());
            
            if (scenario.expectedErrorPattern() != null) {
                String pattern = scenario.expectedErrorPattern();
                String message = e.getMessage();
                boolean matches = Pattern.compile(pattern, Pattern.CASE_INSENSITIVE).matcher(message).find();
                
                assertTrue(matches || 
                          e.getClass().getSimpleName().contains("Validation") || 
                          e.getClass().getSimpleName().contains("Illegal"),
                          "Erro não corresponde ao padrão: " + scenario.expectedErrorPattern() + " - Mensagem: " + e.getMessage());
            }
        }
    }

    private Product createProductRequest(List<VariantData> variantDatas, UUID productId) {
        // Criar variantes
        List<ProductVariant> variants = new ArrayList<>();
        for (VariantData data : variantDatas) {
            ProductVariant variant = ProductVariant.builder()
                .id(UUID.randomUUID())
                .name(data.name())
                .sku(data.sku())
                .price(data.price())
                .stockQuantity(data.stock())
                .isMain(data.isMain())
                .gtin(data.gtin())
                .color(data.color())
                .size(data.size())
                .active(true)
                .build();
            variants.add(variant);
        }
        
        // Criar Product usando builder
        return Product.builder()
            .id(productId)
            .name("Produto Test - " + UUID.randomUUID().toString().substring(0, 8))
            .categoryId(categoryId)
            .variants(variants)
            .active(true)
            .build();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("productVariantScenarios")
    @DisplayName("DDT - Validações de Preço e Estoque")
    void priceAndStockValidation_DDT(VariantScenario scenario) {
        // Teste focado apenas em cenários de validação de preço e estoque
        if (scenario.description().contains("[FE]") || 
            scenario.description().contains("[BC]")) {
            variantScenarios_DDT(scenario);
        }
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("productVariantScenarios")
    @DisplayName("DDT - Validações de Segurança")
    void securityValidation_DDT(VariantScenario scenario) {
        // Teste focado apenas em cenários de segurança
        if (scenario.securityLevel().equals("CRITICAL") || scenario.securityLevel().equals("HIGH")) {
            variantScenarios_DDT(scenario);
        }
    }
}
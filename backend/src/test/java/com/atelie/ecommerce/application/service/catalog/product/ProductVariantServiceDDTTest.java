package com.atelie.ecommerce.application.service.catalog.product;

import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.domain.catalog.product.dto.CreateVariantRequest;
import com.atelie.ecommerce.domain.exception.ConflictException;
import com.atelie.ecommerce.domain.exception.InvalidEntityException;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.inventory.MovementType;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductVariantRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.mapper.ProductPersistenceMapper;
import com.atelie.ecommerce.application.service.inventory.InventoryService;
import com.atelie.ecommerce.domain.common.validation.SecurityValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ProductVariantServiceDDTTest {

    @Mock
    private JpaProductRepository productRepository;

    @Mock
    private JpaProductVariantRepository variantRepository;

    @Mock
    private GtinGeneratorService gtinGenerator;

    @Mock
    private InventoryService inventoryService;

    @Mock
    private ProductPersistenceMapper persistenceMapper;

    @Mock
    private SecurityValidator securityValidator;

    @InjectMocks
    private ProductVariantService productVariantService;

    private UUID existingProductId;

    @BeforeEach
    void setUp() {
        existingProductId = UUID.randomUUID();
    }

    record VariantServiceScenario(
        String testId,
        String description,
        boolean productExists,
        boolean skuExists,
        boolean shouldFail,
        Class<? extends Exception> expectedException,
        String expectedMessage,
        boolean addInventoryMovement,
        Integer initialStock,
        BigDecimal price
    ) {}

    static Stream<VariantServiceScenario> variantServiceScenarios() {
        return Stream.of(
            new VariantServiceScenario(
                "VS01", "[CF] Criar variante com dados completos",
                true, false, false, null, null, true, 10, new BigDecimal("150.00")
            ),
            new VariantServiceScenario(
                "VS02", "[CF] Criar variante com SKU automático",
                true, false, false, null, null, true, 5, new BigDecimal("200.00")
            ),
            new VariantServiceScenario(
                "VS03", "[CF] Criar variante com estoque zero",
                true, false, false, null, null, false, 0, new BigDecimal("100.00")
            ),
            new VariantServiceScenario(
                "VS04", "[CF] Criar variante usando preço do produto pai",
                true, false, false, null, null, true, 10, null
            ),
            new VariantServiceScenario(
                "VS05", "[CF] Criar variante com preço zero válido",
                true, false, false, null, null, true, 100, BigDecimal.ZERO
            ),
            new VariantServiceScenario(
                "VS06", "[FE] Produto pai não encontrado",
                false, false, true, NotFoundException.class, "Produto pai não encontrado", false, 10, new BigDecimal("150.00")
            ),
            new VariantServiceScenario(
                "VS07", "[FE] SKU duplicado (fornecido pelo usuário)",
                true, true, true, ConflictException.class, "SKU já existe", false, 10, new BigDecimal("150.00")
            ),
            new VariantServiceScenario(
                "VS08", "[BC] GTIN automático gerado",
                true, false, false, null, null, true, 10, new BigDecimal("150.00")
            ),
            new VariantServiceScenario(
                "VS09", "[BC] Stock inicial nulo usa zero",
                true, false, false, null, null, false, null, new BigDecimal("150.00")
            ),
            new VariantServiceScenario(
                "VS10", "[BC] Preço negativo",
                true, false, false, null, null, true, 10, new BigDecimal("-10.00")
            ),
            new VariantServiceScenario(
                "VS11", "[SI] Path traversal no SKU",
                true, false, true, InvalidEntityException.class, "Path Traversal detectado", false, 10, new BigDecimal("150.00")
            ),
            new VariantServiceScenario(
                "VS12", "[SI] SQL Injection no GTIN",
                true, false, true, InvalidEntityException.class, "SQL Injection detectado", false, 10, new BigDecimal("150.00")
            )
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("variantServiceScenarios")
    @DisplayName("DDT - ProductVariantService Operations")
    void variantService_DDT(VariantServiceScenario scenario) {
        CreateVariantRequest request = new CreateVariantRequest(
            "SKU-TEST-" + scenario.testId(),
            "1234567890" + scenario.testId().substring(2),
            scenario.price(),
            scenario.initialStock(),
            "Vermelho",
            "M"
        );

        try {
            if (scenario.productExists()) {
                ProductEntity productEntity = ProductEntity.builder()
                    .id(existingProductId)
                    .name("Produto Teste")
                    .price(new BigDecimal("100.00"))
                    .build();
                lenient().when(productRepository.findById(existingProductId)).thenReturn(Optional.of(productEntity));
            } else {
                lenient().when(productRepository.findById(existingProductId)).thenReturn(Optional.empty());
            }

            lenient().when(variantRepository.existsBySku(anyString())).thenReturn(scenario.skuExists());
            lenient().when(gtinGenerator.generateInternalEan13()).thenReturn("1234567890128");

            // Mock do SecurityValidator para simular as falhas de hardening
            if (scenario.testId().equals("VS11")) { // Path Traversal
                doThrow(new com.atelie.ecommerce.domain.exception.InvalidEntityException("Path Traversal detectado"))
                    .when(securityValidator).validateField(anyString(), anyString(), anyBoolean(), anyBoolean(), anyBoolean());
            } else if (scenario.testId().equals("VS12")) { // SQLi
                doThrow(new com.atelie.ecommerce.domain.exception.InvalidEntityException("SQL Injection detectado"))
                    .when(securityValidator).validateField(anyString(), anyString(), anyBoolean(), anyBoolean(), anyBoolean());
            }

            if (!scenario.shouldFail()) {
                ProductVariantEntity savedVariant = ProductVariantEntity.builder()
                    .id(UUID.randomUUID())
                    .sku("SKU-TEST-" + scenario.testId())
                    .price(scenario.price() != null ? scenario.price() : new BigDecimal("100.00"))
                    .stockQuantity(scenario.initialStock() != null ? scenario.initialStock() : 0)
                    .build();

                lenient().when(variantRepository.save(any(ProductVariantEntity.class))).thenReturn(savedVariant);

                lenient().when(persistenceMapper.toDomainVariant(any(ProductVariantEntity.class))).thenReturn(
                    ProductVariant.builder()
                        .id(savedVariant.getId())
                        .sku(savedVariant.getSku())
                        .build()
                );
            }

            ProductVariant result = productVariantService.create(existingProductId, request);

            if (scenario.shouldFail()) {
                fail("Deveria ter falhado: " + scenario.description());
            }

            assertNotNull(result);
            verify(variantRepository, times(1)).save(any(ProductVariantEntity.class));

            if (scenario.addInventoryMovement()) {
                verify(inventoryService, times(1)).addMovement(
                    any(UUID.class), eq(MovementType.IN), anyInt(), anyString(), eq("ProductVariantService"));
            } else {
                verify(inventoryService, never()).addMovement(any(), any(), anyInt(), any(), any());
            }

        } catch (Exception e) {
            if (!scenario.shouldFail()) {
                fail("Não deveria ter falhado: " + scenario.description() + " -> " + e.getMessage());
            }
            if (scenario.expectedException() != null) {
                assertTrue(scenario.expectedException().isInstance(e),
                    "Esperado: " + scenario.expectedException().getName() + ", obtido: " + e.getClass().getName());
            }
            if (scenario.expectedMessage() != null) {
                assertTrue(e.getMessage().toLowerCase().contains(scenario.expectedMessage().toLowerCase()),
                    "Mensagem não contém '" + scenario.expectedMessage() + "': " + e.getMessage());
            }
        }
    }

    @DisplayName("[CF] VS14: Listar variantes por produto")
    @ParameterizedTest
    @MethodSource("variantServiceScenarios")
    void listByProduct_ValidRequest_ReturnsPagedVariants(VariantServiceScenario scenario) {
        Pageable pageable = PageRequest.of(0, 10);

        ProductVariantEntity variantEntity = ProductVariantEntity.builder()
            .id(UUID.randomUUID())
            .sku("SKU-LIST-001")
            .price(new BigDecimal("150.00"))
            .stockQuantity(10)
            .build();

        Page<ProductVariantEntity> variantPage = new PageImpl<>(List.of(variantEntity), pageable, 1);

        when(variantRepository.findByProductId(existingProductId, pageable)).thenReturn(variantPage);

        when(persistenceMapper.toDomainVariantsPage(variantPage)).thenReturn(
            new PageImpl<>(List.of(ProductVariant.builder()
                .id(variantEntity.getId())
                .sku(variantEntity.getSku())
                .build()), pageable, 1));

        Page<ProductVariant> result = productVariantService.listByProduct(existingProductId, pageable);

        assertNotNull(result);
        assertEquals(1, result.getTotalElements());
        verify(variantRepository, times(1)).findByProductId(existingProductId, pageable);
    }
}
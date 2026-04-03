package com.atelie.ecommerce.application.service.catalog.product;

import com.atelie.ecommerce.domain.catalog.gateway.CategoryGateway;
import com.atelie.ecommerce.domain.catalog.gateway.ProductGateway;
import com.atelie.ecommerce.domain.catalog.model.Category;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.mapper.ProductPersistenceMapper;
import com.atelie.ecommerce.infrastructure.persistence.service.jpa.JpaServiceProviderRepository;
import com.atelie.ecommerce.infrastructure.service.media.CloudinaryService;
import com.atelie.ecommerce.application.service.inventory.InventoryService;
import com.atelie.ecommerce.application.service.ai.AiContentService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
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

    @InjectMocks
    private ProductService productService;

    private UUID categoryId;

    @BeforeEach
    void setUp() {
        categoryId = UUID.randomUUID();
        
        lenient().when(persistenceMapper.toDomain(any())).thenAnswer(inv -> {
            ProductEntity entity = inv.getArgument(0);
            if (entity == null) return null;
            return Product.builder()
                .id(entity.getId())
                .name(entity.getName())
                .variants(entity.getVariants() != null ? entity.getVariants().stream()
                    .map(v -> ProductVariant.builder()
                        .id(v.getId())
                        .sku(v.getSku())
                        .name(v.getName())
                        .isMain(v.getIsMain())
                        .build())
                    .toList() : List.of())
                .build();
        });
    }

    record VariantScenario(
        String description,
        List<VariantData> variants,
        int expectedMainCount,
        boolean shouldFail
    ) {}

    record VariantData(
        String name,
        boolean isMain,
        BigDecimal price
    ) {}

    static Stream<VariantScenario> productUpdateScenarios() {
        return Stream.of(
            new VariantScenario(
                "Cenário 1: Troca simples da variante principal entre duas existentes",
                List.of(
                    new VariantData("V1", false, new BigDecimal("10.00")),
                    new VariantData("V2", true, new BigDecimal("20.00"))
                ),
                1,
                false
            ),
            new VariantScenario(
                "Cenário 2: Múltiplas variantes novas, apenas uma principal",
                List.of(
                    new VariantData("V1", true, new BigDecimal("10.00")),
                    new VariantData("V2", false, new BigDecimal("20.00")),
                    new VariantData("V3", false, new BigDecimal("30.00"))
                ),
                1,
                false
            ),
            new VariantScenario(
                "Cenário 3: Tentativa de salvar SEM variante principal (deve eleger uma automaticamente)",
                List.of(
                    new VariantData("V1", false, new BigDecimal("10.00")),
                    new VariantData("V2", false, new BigDecimal("20.00"))
                ),
                1,
                false
            )
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("productUpdateScenarios")
    @DisplayName("DDT - Verificação da Constraint de Variante Principal")
    void verifyMainVariantConstraint(VariantScenario scenario) {
        // Mocking para o Save inicial
        when(categoryGateway.findById(any())).thenReturn(Optional.of(Category.builder().id(categoryId).active(true).build()));
        when(productGateway.save(any(ProductEntity.class))).thenAnswer(i -> (ProductEntity) i.getArgument(0));

        // 1. Criar produto inicial
        List<ProductVariant> initialVariants = new ArrayList<>();
        initialVariants.add(ProductVariant.builder()
                .name("V1")
                .sku("SKU-DDT-I-" + UUID.randomUUID())
                .price(new BigDecimal("50.00"))
                .isMain(true)
                .active(true)
                .stockQuantity(10)
                .build());
        
        Product productRequest = Product.builder()
                .name("Produto DDT")
                .categoryId(categoryId)
                .variants(initialVariants)
                .active(true)
                .build();
        
        Product saved = productService.saveProduct(productRequest, null);
        UUID productId = saved.getId();
        if (productId == null) productId = UUID.randomUUID();
        
        // Mocking para o Update
        ProductEntity existingEntity = new ProductEntity();
        existingEntity.setId(productId);
        existingEntity.setName(saved.getName());
        existingEntity.setVariants(new ArrayList<>());
        
        when(productGateway.findByIdWithLock(productId)).thenReturn(Optional.of(existingEntity));

        // 2. Preparar Payload do Update
        List<ProductVariant> updateVariants = new ArrayList<>();
        for (VariantData data : scenario.variants()) {
            updateVariants.add(ProductVariant.builder()
                    .name(data.name())
                    .sku("SKU-DDT-U-" + UUID.randomUUID())
                    .price(data.price())
                    .isMain(data.isMain())
                    .active(true)
                    .stockQuantity(10)
                    .build());
        }
        
        Product updateRequest = Product.builder()
                .id(productId)
                .name("Produto DDT Atualizado")
                .categoryId(categoryId)
                .variants(updateVariants)
                .active(true)
                .build();

        // 3. Executar e Validar
        Product updated = productService.updateProduct(productId, updateRequest, null);
        assertNotNull(updated);

        // Validar no entity que foi passado para o save do gateway
        verify(productGateway, atLeastOnce()).save(argThat((ProductEntity entity) -> {
            if (entity.getVariants() == null) return false;
            long mainCountCount = entity.getVariants().stream().filter(ProductVariantEntity::getIsMain).count();
            return mainCountCount == (long) scenario.expectedMainCount();
        }));
    }
}

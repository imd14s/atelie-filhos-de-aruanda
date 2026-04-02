package com.atelie.ecommerce.application.service.catalog.product;

import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductVariantRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
import com.atelie.ecommerce.infrastructure.persistence.category.JpaCategoryRepository;
import com.atelie.ecommerce.infrastructure.persistence.category.CategoryEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
public class ProductVariantDDTTest {

    @Autowired
    private ProductService productService;

    @Autowired
    private JpaProductRepository productRepository;

    @Autowired
    private JpaProductVariantRepository variantRepository;

    @Autowired
    private JpaCategoryRepository categoryRepository;

    private UUID categoryId;

    @BeforeEach
    void setUp() {
        CategoryEntity category = new CategoryEntity();
        category.setId(UUID.randomUUID());
        category.setName("DDT Category");
        category.setActive(true);
        category = categoryRepository.save(category);
        categoryId = category.getId();
    }

    /**
     * Record para definir o cenário de teste (Input -> Expectation)
     */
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
        // 1. Criar produto inicial com V1 sendo MAIN
        List<ProductVariant> initialVariants = new ArrayList<>();
        initialVariants.add(ProductVariant.builder()
                .name("V1")
                .sku("SKU-DDT-1-" + UUID.randomUUID().toString().substring(0, 8))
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
        
        // 2. Preparar Payload do Update baseado no cenário
        List<ProductVariant> updateVariants = new ArrayList<>();
        int i = 1;
        for (VariantData data : scenario.variants()) {
            updateVariants.add(ProductVariant.builder()
                    .name(data.name())
                    .sku("SKU-DDT-U" + (i++) + "-" + UUID.randomUUID().toString().substring(0, 8))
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
        if (scenario.shouldFail()) {
            assertThrows(Exception.class, () -> productService.updateProduct(productId, updateRequest, null));
        } else {
            Product updated = productService.updateProduct(productId, updateRequest, null);
            
            // Verificar no Banco se temos EXATAMENTE 1 main
            long mainCount = variantRepository.findByProductId(productId).stream()
                    .filter(ProductVariantEntity::getIsMain)
                    .count();
            
            assertEquals(scenario.expectedMainCount(), (int)mainCount, 
                "Falha no cenário: " + scenario.description());
        }
    }
}

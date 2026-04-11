package com.atelie.ecommerce.infrastructure.persistence.product;

import com.atelie.ecommerce.infrastructure.persistence.category.CategoryEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@DisplayName("Arquiteto QA: ProductSpecification - DDT Search Integration")
class ProductSpecificationTest {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private JpaProductRepository repository;
    
    @BeforeEach
    void setup() {
        repository.deleteAll();
        CategoryEntity category = new CategoryEntity("Velas", true);
        entityManager.persistAndFlush(category);

        ProductEntity p1 = new ProductEntity();
        p1.setId(UUID.randomUUID());
        p1.setActive(true);
        p1.setCategory(category);
        p1.setName("Vela de 7 Dias");
        p1.setDescription("Descrição da Vela");
        
        ProductVariantEntity v1 = p1.ensureMainVariant();
        v1.setId(UUID.randomUUID());
        v1.setSku("VELA-7");
        v1.setName("Vela de 7 Dias");
        v1.setStockQuantity(5);
        
        entityManager.persistAndFlush(p1);

        ProductEntity p2 = new ProductEntity();
        p2.setId(UUID.randomUUID());
        p2.setActive(true);
        p2.setCategory(category);
        p2.setName("Tridente de Exú");
        p2.setDescription("Descrição do Tridente");

        ProductVariantEntity v2 = p2.ensureMainVariant();
        v2.setId(UUID.randomUUID());
        v2.setSku("TRIDENTE-01");
        v2.setName("Tridente de Exú");
        v2.setStockQuantity(0);

        entityManager.persistAndFlush(p2);
        
        ProductEntity p3 = new ProductEntity();
        p3.setId(UUID.randomUUID());
        p3.setActive(false);
        p3.setCategory(category);
        p3.setName("Incenso Inativo");

        ProductVariantEntity v3 = p3.ensureMainVariant();
        v3.setId(UUID.randomUUID());
        v3.setSku("INC-01");
        v3.setName("Incenso Inativo");
        v3.setStockQuantity(100);

        entityManager.persistAndFlush(p3);
    }

    record SearchCase(String description, String query, String stockFilter, List<String> expectedNames) {}

    static Stream<SearchCase> searchMatrix() {
        return Stream.of(
            // --- Caminhos Felizes ---
            new SearchCase("Busca simples minúscula", "vela", null, List.of("Vela de 7 Dias")),
            new SearchCase("Busca palavra inteira com acento (no DB tem acento)", "exú", null, List.of("Tridente de Exú")),
            new SearchCase("Busca palavra base sem acento (no DB tem acento)", "exu", null, List.of("Tridente de Exú")),
            new SearchCase("Busca com múltiplos tokens (AND)", "vela 7", null, List.of("Vela de 7 Dias")),
            new SearchCase("Busca por SKU parcial ou exato", "TRIDENTE-01", null, List.of("Tridente de Exú")),
            
            // --- Edge Cases / Borders ---
            new SearchCase("Query null retorna todos (ativos)", null, null, List.of("Vela de 7 Dias", "Tridente de Exú")),
            new SearchCase("Query vazia retorna todos (ativos)", "", null, List.of("Vela de 7 Dias", "Tridente de Exú")),
            new SearchCase("Query apenas espaços retorna todos (ativos)", "   ", null, List.of("Vela de 7 Dias", "Tridente de Exú")),
            
            // --- Injeções / Curingas SQL ---
            new SearchCase("Proteção contra LIKE wildcard %", "%", null, List.of()),
            new SearchCase("Proteção contra LIKE wildcard _", "_", null, List.of()),
            
            // --- Filtros de Estoque ---
            new SearchCase("StockFilter = out", null, "out", List.of("Tridente de Exú")),
            new SearchCase("StockFilter = low", null, "low", List.of("Vela de 7 Dias"))
        );
    }

    @ParameterizedTest(name = "[{index}] {0} - q=''{1}'', stock=''{2}''")
    @MethodSource("searchMatrix")
    void testSearch(SearchCase testCase) {
        Specification<ProductEntity> spec = ProductSpecification.filterProducts(
                testCase.query(),
                null,
                null,
                testCase.stockFilter()
        );

        List<ProductEntity> results = repository.findAll(spec);
        
        List<String> resultNames = results.stream().map(ProductEntity::getName).toList();
        
        assertThat(resultNames)
                .containsExactlyInAnyOrderElementsOf(testCase.expectedNames());
    }
}

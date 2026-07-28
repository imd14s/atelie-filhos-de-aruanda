package com.atelie.ecommerce.infrastructure.persistence.product;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.context.ActiveProfiles;

import com.atelie.ecommerce.infrastructure.persistence.category.CategoryEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;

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
		p1.setTitle("Vela de 7 Dias");
		p1.setDescription("Descrição da Vela");

		ProductVariantEntity v1 = p1.ensureMainVariant();
		v1.setId(UUID.randomUUID());
		v1.setSku("VELA-7");
		v1.setTitle("Vela de 7 Dias");
		v1.setStock(5);

		entityManager.persistAndFlush(p1);

		ProductEntity p2 = new ProductEntity();
		p2.setId(UUID.randomUUID());
		p2.setActive(true);
		p2.setCategory(category);
		p2.setTitle("Tridente de Exú");
		p2.setDescription("Descrição do Tridente");

		ProductVariantEntity v2 = p2.ensureMainVariant();
		v2.setId(UUID.randomUUID());
		v2.setSku("TRIDENTE-01");
		v2.setTitle("Tridente de Exú");
		v2.setStock(0);

		entityManager.persistAndFlush(p2);

		ProductEntity p3 = new ProductEntity();
		p3.setId(UUID.randomUUID());
		p3.setActive(false);
		p3.setCategory(category);
		p3.setTitle("Incenso Inativo");

		ProductVariantEntity v3 = p3.ensureMainVariant();
		v3.setId(UUID.randomUUID());
		v3.setSku("INC-01");
		v3.setTitle("Incenso Inativo");
		v3.setStock(100);

		entityManager.persistAndFlush(p3);

		ProductEntity p4 = new ProductEntity();
		p4.setId(UUID.randomUUID());
		p4.setActive(true);
		p4.setCategory(category);
		p4.setTitle("Produto com Variação Inativa");

		ProductVariantEntity v4 = p4.ensureMainVariant();
		v4.setId(UUID.randomUUID());
		v4.setSku("INACTIVE-VAR-LOW");
		v4.setStock(3);
		v4.setActive(false);

		entityManager.persistAndFlush(p4);
	}

	record SearchCase(String description, String query, String stockFilter, Boolean active, List<String> expectedNames) {
	}

	static Stream<SearchCase> searchMatrix() {
		return Stream.of(
				// --- Caminhos Felizes ---
				new SearchCase("Busca simples minúscula", "vela", null, null, List.of("Vela de 7 Dias")),
				new SearchCase("Busca palavra inteira com acento (no DB tem acento)", "exú", null, null,
						List.of("Tridente de Exú")),
				new SearchCase("Busca palavra base sem acento (no DB tem acento)", "exu", null, null,
						List.of("Tridente de Exú")),
				new SearchCase("Busca com múltiplos tokens (AND)", "vela 7", null, null, List.of("Vela de 7 Dias")),

				// --- Edge Cases / Borders ---
				new SearchCase("Query null retorna apenas ativos", null, null, null,
						List.of("Vela de 7 Dias", "Tridente de Exú", "Produto com Variação Inativa")),
				new SearchCase("Query vazia retorna apenas ativos", "", null, null,
						List.of("Vela de 7 Dias", "Tridente de Exú", "Produto com Variação Inativa")),
				new SearchCase("Query null com active=false retorna todos (admin)", null, null, false,
						List.of("Vela de 7 Dias", "Tridente de Exú", "Incenso Inativo", "Produto com Variação Inativa")),

				// --- Proteção contra Falsos Positivos (1-2 caracteres) ---
				new SearchCase("Query com 1 caractere não retorna nada", "a", null, null, List.of()),
				new SearchCase("Query com 2 caracteres não retorna nada", "ab", null, null, List.of()),

				// --- Injeções / Curingas SQL ---
				new SearchCase("Proteção contra LIKE wildcard %", "%", null, null, List.of()),
				new SearchCase("Proteção contra LIKE wildcard _", "_", null, null, List.of()),

				// --- Filtros de Estoque ---
				new SearchCase("StockFilter = out", null, "out", null, List.of("Tridente de Exú")),
				new SearchCase("StockFilter = low", null, "low", null, List.of("Vela de 7 Dias")),
				new SearchCase("Variante inativa com estoque baixo não deve aparecer no filtro", null, "low", null, List.of("Vela de 7 Dias")),
				
				// --- Filtros Combinados (DDT Avançado) ---
				new SearchCase("Busca 'vela' + low stock", "vela", "low", null, List.of("Vela de 7 Dias")),
				new SearchCase("Busca 'tridente' + out of stock", "tridente", "out", null, List.of("Tridente de Exú")));
	}

	@ParameterizedTest(name = "[{index}] {0} - q=''{1}'', stock=''{2}'', active={3}")
	@MethodSource("searchMatrix")
	void testSearch(SearchCase testCase) {
		Specification<ProductEntity> spec = ProductSpecification.filterProducts(testCase.query(), null,
				testCase.stockFilter(), testCase.active());

		List<ProductEntity> results = repository.findAll(spec);

		List<String> resultNames = results.stream().map(ProductEntity::getTitle).toList();

		assertThat(resultNames).containsExactlyInAnyOrderElementsOf(testCase.expectedNames());
	}

    @Test
    void shouldFilterByAggregatedStock() {
        // Criar produto com 3 variantes
        // V1: 5 (active), V2: 3 (active), V3: 20 (inactive) -> Sum Active: 8 (Low Stock)
        ProductEntity product = ProductEntity.builder()
                .id(UUID.randomUUID())
                .title("Produto Agregado")
                .active(true)
                .variants(new ArrayList<>())
                .build();
        
product.getVariants().add(ProductVariantEntity.builder().id(UUID.randomUUID()).product(product).title("Produto Agregado").stock(5).active(true).build());
		product.getVariants().add(ProductVariantEntity.builder().id(UUID.randomUUID()).product(product).title("Produto Agregado").stock(3).active(true).build());
		product.getVariants().add(ProductVariantEntity.builder().id(UUID.randomUUID()).product(product).title("Produto Agregado").stock(20).active(false).build());
        
        entityManager.persist(product);
        entityManager.flush();

        // Filtro Low Stock (Aggregated) + Nome para isolar este teste de outros mocks
        Specification<ProductEntity> spec = ProductSpecification.filterProducts("Agregado", null, "low", null);
        List<ProductEntity> results = repository.findAll(spec);

        assertThat(results).hasSize(1);
        assertThat(results.get(0).getTitle()).isEqualTo("Produto Agregado");
    }

    @Test
    void shouldFindProductByVariantName() {
        ProductEntity product = ProductEntity.builder()
                .id(UUID.randomUUID())
                .title("Camiseta de Aruanda")
                .active(true)
                .variants(new ArrayList<>())
                .build();
        
        product.getVariants().add(ProductVariantEntity.builder()
                .id(UUID.randomUUID())
                .product(product)
                .title("Branca G")
                .sku("CAM-BR-G")
                .active(true)
                .stock(50)
                .build());
        
        entityManager.persist(product);
        entityManager.flush();

        Specification<ProductEntity> spec = ProductSpecification.filterProducts("branca", null, null, null);
        assertThat(repository.findAll(spec)).hasSize(1);
    }

    @Test
    void shouldNotFindBySkuAfterScopeReduction() {
        ProductEntity product = ProductEntity.builder()
                .id(UUID.randomUUID())
                .title("Camiseta de Aruanda")
                .active(true)
                .variants(new ArrayList<>())
                .build();
        
        product.getVariants().add(ProductVariantEntity.builder()
                .id(UUID.randomUUID())
                .product(product)
                .title("Branca G")
                .sku("CAM-BR-G")
                .active(true)
                .stock(50)
                .build());
        
        entityManager.persist(product);
        entityManager.flush();

        Specification<ProductEntity> spec = ProductSpecification.filterProducts("CAM-BR-G", null, null, null);
        assertThat(repository.findAll(spec)).isEmpty();
    }
}

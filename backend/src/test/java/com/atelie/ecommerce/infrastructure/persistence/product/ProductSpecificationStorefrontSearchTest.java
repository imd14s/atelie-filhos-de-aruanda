package com.atelie.ecommerce.infrastructure.persistence.product;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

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

import com.atelie.ecommerce.infrastructure.persistence.category.CategoryEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;

/**
 * Integration tests (DDT) for the storefront header search.
 *
 * <p>
 * Validates {@link ProductSpecification#storefrontSearch(String, UUID)} against a
 * real (H2/PostgreSQL-mode) database. The storefront search must match a query
 * token against the variant title, color or size, be accent-insensitive,
 * tolerate PT-BR plurals (e.g. "saias" finding "saia") and accept queries as
 * short as a single character — covering the header autocomplete use case.
 * </p>
 */
@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@DisplayName("Arquiteto QA: ProductSpecification.storefrontSearch - DDT")
class ProductSpecificationStorefrontSearchTest {

	@Autowired
	private TestEntityManager entityManager;

	@Autowired
	private JpaProductRepository repository;

	/**
	 * Seeds three products whose variants exercise title/color/size matching.
	 */
	@BeforeEach
	void setup() {
		repository.deleteAll();
		CategoryEntity category = new CategoryEntity("Moda", true);
		entityManager.persistAndFlush(category);

		persistProduct(category, "Saia Longa", "Saia Longa", "Preta", "M");
		persistProduct(category, "Saia Curta", "Saia Curta", "Rosa", "G");
		persistProduct(category, "Túnica Bordada", "Túnica Bordada", "Branca", "P");
	}

	/**
	 * Persists a product with a single variant carrying title, color and size.
	 *
	 * @param category
	 *            owning category
	 * @param productTitle
	 *            product display title
	 * @param variantTitle
	 *            variant title (searchable)
	 * @param color
	 *            variant color (searchable)
	 * @param size
	 *            variant size (searchable)
	 */
	private void persistProduct(CategoryEntity category, String productTitle, String variantTitle, String color,
			String size) {
		ProductEntity product = new ProductEntity();
		product.setId(UUID.randomUUID());
		product.setActive(true);
		product.setCategory(category);
		product.setTitle(productTitle);

		ProductVariantEntity variant = product.ensureMainVariant();
		variant.setId(UUID.randomUUID());
		variant.setSku(variantTitle.replace(' ', '-'));
		variant.setTitle(variantTitle);
		variant.setColor(color);
		variant.setSize(size);
		variant.setStock(10);

		entityManager.persistAndFlush(product);
	}

	record SearchCase(String description, String query, List<String> expectedTitles) {
	}

	static Stream<SearchCase> searchMatrix() {
		return Stream.of(
				// --- Título da variante ---
				new SearchCase("Título singular casa ambas as saias", "saia",
						List.of("Saia Longa", "Saia Curta")),
				new SearchCase("Plural 'saias' casa o título singular 'saia'", "saias",
						List.of("Saia Longa", "Saia Curta")),

				// --- Cor ---
				new SearchCase("Busca por cor 'rosa'", "rosa", List.of("Saia Curta")),
				new SearchCase("Cor acento-insensível ('tunica' sem acento)", "tunica",
						List.of("Túnica Bordada")),

				// --- Tamanho ---
				new SearchCase("Busca por tamanho 'm' casa size M", "m", List.of("Saia Longa")),

				// --- Título + Cor (tokens em colunas diferentes, AND) ---
				new SearchCase("Título + cor: 'saia preta'", "saia preta", List.of("Saia Longa")),
				new SearchCase("Título plural + cor: 'saias preta'", "saias preta", List.of("Saia Longa")),
				new SearchCase("Título + cor sem casamento conjunto: 'saia branca'", "saia branca", List.of()),

				// --- Caractere único (header autocomplete) ---
				new SearchCase("Uma letra 'p' casa cor Preta e tamanho P", "p",
						List.of("Saia Longa", "Túnica Bordada")),

				// --- Sem resultado ---
				new SearchCase("Termo inexistente", "vestido", List.of()));
	}

	@ParameterizedTest(name = "[{index}] {0} - q=''{1}''")
	@MethodSource("searchMatrix")
	void testStorefrontSearch(SearchCase testCase) {
		Specification<ProductEntity> spec = ProductSpecification.storefrontSearch(testCase.query(), null);

		List<ProductEntity> results = repository.findAll(spec);
		List<String> resultTitles = new ArrayList<>(results.stream().map(ProductEntity::getTitle).toList());

		assertThat(resultTitles).containsExactlyInAnyOrderElementsOf(testCase.expectedTitles());
	}
}

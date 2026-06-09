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
 * Regression tests mirroring the real production data shape reported on the
 * storefront header search. The descriptive name lives on the VARIANT title
 * (not on a product-level column), each color is a separate variant, and the
 * search scope is intentionally limited to variant title + color + size.
 *
 * <p>
 * Reproduces the failures reported for the product "Saia Em Cetim Com 3 M De
 * Roda Umbanda Candomble": searching "saia cetim", "saia preta" and the single
 * common letter "a" (a PT-BR stop word) must all return the product.
 * </p>
 */
@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@DisplayName("Arquiteto QA: storefrontSearch - dado real (variante título+cor+tamanho)")
class StorefrontSearchRealDataTest {

	private static final String SAIA = "Saia Em Cetim Com 3 M De Roda Umbanda Candomble";

	@Autowired
	private TestEntityManager entityManager;

	@Autowired
	private JpaProductRepository repository;

	/**
	 * Seeds the "Saia Em Cetim" product with one variant per color (all sharing
	 * the descriptive variant title, size "Unico") plus an unrelated product.
	 */
	@BeforeEach
	void setup() {
		repository.deleteAll();
		CategoryEntity category = new CategoryEntity("Saias", true);
		entityManager.persistAndFlush(category);

		ProductEntity saia = new ProductEntity();
		saia.setId(UUID.randomUUID());
		saia.setActive(true);
		saia.setCategory(category);
		saia.setTitle(SAIA);

		// Variante principal já nasce com o título do produto via ensureMainVariant.
		ProductVariantEntity main = saia.ensureMainVariant();
		main.setId(UUID.randomUUID());
		main.setSku("SAIA-PRETA");
		main.setColor("Preta");
		main.setSize("Unico");
		main.setStock(10);

		addVariant(saia, "SAIA-ROXA", SAIA + " Roxa", "Roxa", "Unico");
		addVariant(saia, "SAIA-VERM", SAIA, "Vermelha", "Unico");

		entityManager.persistAndFlush(saia);

		ProductEntity guia = new ProductEntity();
		guia.setId(UUID.randomUUID());
		guia.setActive(true);
		guia.setCategory(category);
		guia.setTitle("Guia de Oxóssi Verde");
		ProductVariantEntity guiaMain = guia.ensureMainVariant();
		guiaMain.setId(UUID.randomUUID());
		guiaMain.setSku("GUIA-VERDE");
		guiaMain.setColor("Verde");
		guiaMain.setSize("Unico");
		guiaMain.setStock(5);
		entityManager.persistAndFlush(guia);
	}

	/**
	 * Adds a non-main variant carrying its own title, color and size.
	 */
	private void addVariant(ProductEntity product, String sku, String title, String color, String size) {
		ProductVariantEntity variant = ProductVariantEntity.builder().id(UUID.randomUUID()).product(product).sku(sku)
				.title(title).color(color).size(size).stock(10).active(true).build();
		product.getVariants().add(variant);
	}

	record SearchCase(String description, String query, List<String> expectedTitles) {
	}

	static Stream<SearchCase> searchMatrix() {
		return Stream.of(
				new SearchCase("'saia cetim' casa o título da variante", "saia cetim", List.of(SAIA)),
				new SearchCase("Plural 'saias cetim'", "saias cetim", List.of(SAIA)),
				new SearchCase("Título + cor: 'saia preta'", "saia preta", List.of(SAIA)),
				new SearchCase("Título + cor: 'saia roxa'", "saia roxa", List.of(SAIA)),
				new SearchCase("Trecho do meio: 'umbanda candomble'", "umbanda candomble", List.of(SAIA)),
				new SearchCase("Uma letra 'a' (stop word) ainda retorna", "a",
						List.of(SAIA, "Guia de Oxóssi Verde")),
				new SearchCase("Cor isolada: 'verde'", "verde", List.of("Guia de Oxóssi Verde")),
				new SearchCase("Inexistente", "vestido", List.of()));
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

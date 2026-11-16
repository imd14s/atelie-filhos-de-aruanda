package com.atelie.ecommerce.integration.catalog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.application.service.catalog.product.ProductVariantService;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductVariantRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;

/**
 * Testes de integração da busca de variantes. Cobrem a regressão em que a
 * busca por texto consultava o atributo inexistente {@code name} na entidade
 * (o atributo real é {@code title}), o que estourava
 * {@code IllegalArgumentException} em runtime.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
@DisplayName("[DDT] ProductVariantSearch - Integration Tests")
class ProductVariantSearchIntegrationDDTTest {

	@Autowired
	private ProductVariantService variantService;

	@Autowired
	private JpaProductRepository productRepository;

	@Autowired
	private JpaProductVariantRepository variantRepository;

	@BeforeEach
	void setUp() {
		variantRepository.deleteAll();
		productRepository.deleteAll();

		ProductEntity product = new ProductEntity();
		product.setId(UUID.randomUUID());
		product.setTitle("Velas");
		product.setStock(30);
		product.setActive(true);
		product = productRepository.save(product);

		createVariant(product, "SKU-VELA-1", "Vela Vermelha Encantada", "Vermelha", "P");
		createVariant(product, "SKU-VELA-2", "Vela Branca", "Branca", "M");
		createVariant(product, "SKU-GUIA-1", "Guia Espiritual", "Azul", "G");
	}

	record SearchScenario(String description, String query, int expectedCount, String expectedSku) {
	}

	static Stream<SearchScenario> searchScenarios() {
		return Stream.of(
				new SearchScenario("V4 - Busca por titulo da variante", "encantada", 1, "SKU-VELA-1"),
				new SearchScenario("V5 - Busca por cor da variante", "azul", 1, "SKU-GUIA-1"),
				new SearchScenario("V6 - Busca por tamanho da variante", "g", 1, "SKU-GUIA-1"),
				new SearchScenario("V7 - Busca por SKU da variante", "SKU-VELA-2", 1, "SKU-VELA-2"),
				new SearchScenario("V8 - Busca sem resultado", "inexistente", 0, null));
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("searchScenarios")
	@DisplayName("searchAndFilterVariants() - busca textual de variantes")
	void searchAndFilterVariants_ShouldMatchVariants(SearchScenario scenario) {
		Page<ProductVariant> result = variantService.searchAndFilterVariants(scenario.query(), null, null,
				PageRequest.of(0, 10));

		assertEquals(scenario.expectedCount(), result.getTotalElements(), scenario.description());
		if (scenario.expectedSku() != null) {
			List<String> skus = result.getContent().stream().map(ProductVariant::getSku).toList();
			assertTrue(skus.contains(scenario.expectedSku()), scenario.description() + " - esperado " + scenario.expectedSku()
					+ " em " + skus);
		}
	}

	/**
	 * Cria uma variante de teste.
	 *
	 * @param product
	 *            Produto pai da variante.
	 * @param sku
	 *            SKU da variante.
	 * @param title
	 *            Título da variante.
	 * @param color
	 *            Cor da variante.
	 * @param size
	 *            Tamanho da variante.
	 */
	private void createVariant(ProductEntity product, String sku, String title, String color, String size) {
		ProductVariantEntity variant = new ProductVariantEntity();
		variant.setId(UUID.randomUUID());
		variant.setProduct(product);
		variant.setSku(sku);
		variant.setTitle(title);
		variant.setColor(color);
		variant.setSize(size);
		variant.setStock(10);
		variant.setPrice(BigDecimal.TEN);
		variant.setIsMain(false);
		variant.setActive(true);
		variantRepository.save(variant);
	}
}

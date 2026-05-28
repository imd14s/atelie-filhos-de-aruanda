package com.atelie.ecommerce.integration.catalog;

import static org.junit.jupiter.api.Assertions.*;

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

import com.atelie.ecommerce.application.service.catalog.product.ProductService;
import com.atelie.ecommerce.application.service.catalog.product.ProductVariantService;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductVariantRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
public class ProductCatalogIntegrationDDTTest {

	@Autowired
	private ProductService productService;

	@Autowired
	private ProductVariantService variantService;

	@Autowired
	private JpaProductRepository productRepository;

	@Autowired
	private JpaProductVariantRepository variantRepository;

	private UUID categoryId = UUID.randomUUID();

	@BeforeEach
	void setUp() {
		variantRepository.deleteAll();
		productRepository.deleteAll();

		// Produto A: 2 variantes (Estoque 0 e 10). Total = 10.
		ProductEntity prodA = createProduct("Produto A", 10);
		createVariant(prodA, "SKU-A-0", 0, true);
		createVariant(prodA, "SKU-A-10", 10, false);

		// Produto B: 1 variante (Estoque 0). Total = 0.
		ProductEntity prodB = createProduct("Produto B", 0);
		createVariant(prodB, "SKU-B-0", 0, true);

		// Produto C: 1 variante (Estoque 5). Total = 5.
		ProductEntity prodC = createProduct("Produto C", 5);
		createVariant(prodC, "SKU-C-5", 5, true);
	}

	private ProductEntity createProduct(String name, int totalStock) {
		ProductEntity entity = new ProductEntity();
		entity.setId(UUID.randomUUID());
		entity.setTitle(name);
		entity.setStock(totalStock);
		entity.setActive(true);
		return productRepository.save(entity);
	}

	private void createVariant(ProductEntity product, String sku, int stock, boolean isMain) {
		ProductVariantEntity variant = new ProductVariantEntity();
		variant.setId(UUID.randomUUID());
		variant.setProduct(product);
		variant.setSku(sku);
		variant.setTitle(product.getTitle() + " " + sku);
		variant.setStock(stock);
		variant.setPrice(BigDecimal.TEN);
		variant.setIsMain(isMain);
		variant.setActive(true);
		ProductVariantEntity saved = variantRepository.save(variant);
		if (product.getVariants() == null) {
			product.setVariants(new java.util.ArrayList<>());
		}
		product.getVariants().add(saved);
	}

	record CatalogScenario(
			String id,
			String description,
			String mode, // "product" ou "variant"
			String stockFilter,
			String query,
			int expectedCount,
			String[] expectedSkus
	) {}

	static Stream<CatalogScenario> catalogScenarios() {
		return Stream.of(
				// MODO PRODUTO (Agrupado)
				new CatalogScenario("S1", "Modo Produto: Todos", "product", null, null, 3, new String[]{"SKU-A-0", "SKU-B-0", "SKU-C-5"}),
				new CatalogScenario("S2", "Modo Produto: Sem Estoque (Soma=0)", "product", "out", null, 1, new String[]{"SKU-B-0"}),
				new CatalogScenario("S3", "Modo Produto: Estoque Baixo (Soma <= 10)", "product", "low", null, 2, new String[]{"SKU-A-0", "SKU-C-5"}),
				new CatalogScenario("S4", "Modo Produto: Busca por SKU Secundário", "product", null, "SKU-A-10", 1, new String[]{"SKU-A-0"}),

				// MODO VARIANTE (Individual)
				new CatalogScenario("V1", "Modo Variante: Todos", "variant", null, null, 4, new String[]{"SKU-A-0", "SKU-A-10", "SKU-B-0", "SKU-C-5"}),
				new CatalogScenario("V2", "Modo Variante: Sem Estoque (Individual)", "variant", "out", null, 2, new String[]{"SKU-A-0", "SKU-B-0"}),
				new CatalogScenario("V3", "Modo Variante: Estoque Baixo (Individual)", "variant", "low", null, 2, new String[]{"SKU-A-10", "SKU-C-5"})
		);
	}

	@ParameterizedTest
	@MethodSource("catalogScenarios")
	@DisplayName("DDT: Catalog Integration (Database)")
	void testCatalogIntegration(CatalogScenario scenario) {
		PageRequest pageable = PageRequest.of(0, 10);

		if ("product".equals(scenario.mode())) {
			Page<Product> result = productService.searchAndFilterProducts(scenario.query(), null, scenario.stockFilter(), pageable);
			assertEquals(scenario.expectedCount(), result.getTotalElements(), scenario.description() + " count failed");
			
			// Verifica se os SKUs exibidos são os da variante PRINCIPAL
			List<String> actualSkus = result.getContent().stream()
					.map(p -> p.getVariants().stream().filter(v -> v.getIsMain()).findFirst().get().getSku())
					.toList();
			
			for (String expectedSku : scenario.expectedSkus()) {
				assertTrue(actualSkus.contains(expectedSku), "Missing expected SKU: " + expectedSku + " in " + actualSkus);
			}
		} else {
			Page<ProductVariant> result = variantService.searchAndFilterVariants(scenario.query(), null, scenario.stockFilter(), pageable);
			assertEquals(scenario.expectedCount(), result.getTotalElements(), scenario.description() + " count failed");

			List<String> actualSkus = result.getContent().stream().map(ProductVariant::getSku).toList();
			for (String expectedSku : scenario.expectedSkus()) {
				assertTrue(actualSkus.contains(expectedSku), "Missing expected SKU: " + expectedSku + " in " + actualSkus);
			}
		}
	}
}

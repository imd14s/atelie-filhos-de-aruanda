package com.atelie.ecommerce.infrastructure.persistence.product;

import static org.junit.jupiter.api.Assertions.*;

import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;

import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class ProductVariantRepositoryTest {

	@Autowired
	private TestEntityManager entityManager;

	@Autowired
	private JpaProductVariantRepository repository;

	private ProductEntity product;

	@BeforeEach
	void setup() {
		product = ProductEntity.builder().id(UUID.randomUUID()).active(true).build();
		entityManager.persistAndFlush(product);
	}

	record ConstraintTestCase(String description, String sku, Integer stock, boolean useProduct,
			Class<? extends Throwable> expectedException) {
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("constraintScenarios")
	void constraints_Ddt(ConstraintTestCase testCase) {
		ProductVariantEntity variant = new ProductVariantEntity();
		variant.setSku(testCase.sku);
		variant.setStock(testCase.stock);
		if (testCase.useProduct) {
			variant.setProduct(product);
		}

		if (testCase.expectedException != null) {
			assertThrows(testCase.expectedException, () -> {
				entityManager.persistAndFlush(variant);
			});
		} else {
			assertDoesNotThrow(() -> {
				entityManager.persistAndFlush(variant);
				assertNotNull(variant.getId());
			});
		}
	}

	static Stream<Arguments> constraintScenarios() {
		return Stream.of(
				Arguments.of(new ConstraintTestCase("Sucesso",
						"SKU-REPO-" + UUID.randomUUID().toString().substring(0, 8), 10, true, null)),
				Arguments.of(new ConstraintTestCase("Erro: Sem Produto", "SKU-REPO-456", 10, false, Exception.class)));
	}

	@Test
	@DisplayName("Erro: SKU Duplicado")
	void duplicateSku_ThrowsException() {
		ProductVariantEntity v1 = new ProductVariantEntity();
		v1.setSku("UNIQUE-SKU");
		v1.setProduct(product);
		v1.setStock(10);
		entityManager.persistAndFlush(v1);

		ProductVariantEntity v2 = new ProductVariantEntity();
		v2.setSku("UNIQUE-SKU");
		v2.setProduct(product);
		v2.setStock(5);

		assertThrows(Exception.class, () -> {
			entityManager.persistAndFlush(v2);
		});
	}

	@Test
	@DisplayName("findBySlug retorna a variante pelo slug e existsBySlug funciona")
	void findBySlug_Works() {
		ProductVariantEntity variant = new ProductVariantEntity();
		variant.setSku("SLUG-SKU-1");
		variant.setProduct(product);
		variant.setStock(1);
		variant.setSlug("saia-em-cetim-roxa");
		entityManager.persistAndFlush(variant);
		entityManager.clear();

		var found = repository.findBySlug("saia-em-cetim-roxa");
		assertTrue(found.isPresent());
		assertEquals(variant.getId(), found.get().getId());
		assertTrue(repository.existsBySlug("saia-em-cetim-roxa"));
		assertFalse(repository.existsBySlugAndIdNot("saia-em-cetim-roxa", variant.getId()));
		assertFalse(repository.existsBySlug("nao-existe"));
	}

	@Test
	@DisplayName("Erro: slug duplicado viola índice único")
	void duplicateSlug_ThrowsException() {
		ProductVariantEntity v1 = new ProductVariantEntity();
		v1.setSku("SLUG-DUP-1");
		v1.setProduct(product);
		v1.setStock(1);
		v1.setSlug("dup-slug");
		entityManager.persistAndFlush(v1);

		ProductVariantEntity v2 = new ProductVariantEntity();
		v2.setSku("SLUG-DUP-2");
		v2.setProduct(product);
		v2.setStock(1);
		v2.setSlug("dup-slug");

		assertThrows(Exception.class, () -> entityManager.persistAndFlush(v2));
	}

	@Test
	@DisplayName("Teste de Incremento/Decremento Atômico")
	void atomicStockOperations_Work() {
		ProductVariantEntity v1 = new ProductVariantEntity();
		v1.setSku("STOCK-TEST");
		v1.setProduct(product);
		v1.setStock(10);
		entityManager.persistAndFlush(v1);

		// Decrement
		int updated = repository.decrementStock(v1.getId(), 3);
		assertEquals(1, updated);

		entityManager.clear(); // Refresh from DB
		var found = repository.findById(v1.getId()).orElseThrow();
		assertEquals(7, found.getStock());

		// Increment
		repository.incrementStock(v1.getId(), 5);
		entityManager.clear();
		found = repository.findById(v1.getId()).orElseThrow();
		assertEquals(12, found.getStock());
	}
}

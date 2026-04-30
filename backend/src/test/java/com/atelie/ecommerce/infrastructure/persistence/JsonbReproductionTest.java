package com.atelie.ecommerce.infrastructure.persistence;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import com.atelie.ecommerce.infrastructure.persistence.category.CategoryEntity;
import com.atelie.ecommerce.infrastructure.persistence.category.JpaCategoryRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductVariantRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;

@SpringBootTest
@ActiveProfiles("test")
public class JsonbReproductionTest {

	@Autowired
	private JpaProductVariantRepository variantRepository;

	@Autowired
	private JpaProductRepository productRepository;

	@Autowired
	private JpaCategoryRepository categoryRepository;

	@Test
	public void testSaveVariantWithJsonb() {
		// Create dependency: Category
		CategoryEntity category = new CategoryEntity();
		category.setTitle("Cat");
		category.setId(UUID.randomUUID());
		categoryRepository.save(category);

		// Create dependency: Product
		ProductEntity product = new ProductEntity();
		product.setId(UUID.randomUUID());
		product.setTitle("Prod");
		product.setCategory(category);
		product.ensureMainVariant().setId(UUID.randomUUID());
		productRepository.save(product);

// Save Variant with JSONB
 	ProductVariantEntity variant = new ProductVariantEntity();
 	variant.setProduct(product);
 	variant.setSku("SKU-123");
 	variant.setStock(10);
 	variant.setActive(true);

		variantRepository.save(variant);
	}
}

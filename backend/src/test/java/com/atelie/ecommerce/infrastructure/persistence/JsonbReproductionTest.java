package com.atelie.ecommerce.infrastructure.persistence;

import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductVariantRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.category.JpaCategoryRepository;
import com.atelie.ecommerce.infrastructure.persistence.category.CategoryEntity;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import java.util.UUID;
import java.math.BigDecimal;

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
        category.setName("Cat");
        category.setId(UUID.randomUUID());
        categoryRepository.save(category);

        // Create dependency: Product
        ProductEntity product = new ProductEntity();
        product.setId(UUID.randomUUID());
        product.setName("Prod");
        product.setCategory(category);
        product.ensureMainVariant().setId(UUID.randomUUID());
        productRepository.save(product);

        // Save Variant with JSONB
        ProductVariantEntity variant = new ProductVariantEntity(
                product,
                "SKU-123",
                null,
                null,
                10,
                "{\"color\": \"red\"}",
                true);

        variantRepository.save(variant);
    }
}

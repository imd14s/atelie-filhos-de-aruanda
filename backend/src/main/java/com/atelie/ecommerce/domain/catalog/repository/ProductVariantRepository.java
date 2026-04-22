package com.atelie.ecommerce.domain.catalog.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.atelie.ecommerce.domain.catalog.model.ProductVariant;

public interface ProductVariantRepository {
	Optional<ProductVariant> findById(UUID variantId);

	Optional<ProductVariant> findBySku(String skuCode);

	List<ProductVariant> findByProductId(UUID productId);

	ProductVariant saveEntity(ProductVariant variant);
}

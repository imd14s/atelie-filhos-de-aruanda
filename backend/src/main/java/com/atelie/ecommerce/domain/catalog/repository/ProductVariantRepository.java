package com.atelie.ecommerce.domain.catalog.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.atelie.ecommerce.domain.catalog.model.ProductVariant;

public interface ProductVariantRepository {
    Optional<ProductVariant> findById(UUID id);
    Optional<ProductVariant> findBySku(String sku);
    List<ProductVariant> findByProductId(UUID productId);
    ProductVariant save(ProductVariant variant);
}

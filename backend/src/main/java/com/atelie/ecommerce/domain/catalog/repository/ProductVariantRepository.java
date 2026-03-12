package com.atelie.ecommerce.domain.catalog.repository;

import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import java.util.Optional;
import java.util.UUID;
import java.util.List;

public interface ProductVariantRepository {
    Optional<ProductVariant> findById(UUID id);
    Optional<ProductVariant> findBySku(String sku);
    List<ProductVariant> findByProductId(UUID productId);
    ProductVariant save(ProductVariant variant);
}

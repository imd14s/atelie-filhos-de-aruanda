package com.atelie.ecommerce.domain.catalog.repository;

import com.atelie.ecommerce.domain.catalog.model.Product;
import java.util.Optional;
import java.util.UUID;
import java.util.List;

public interface ProductRepository {
    Optional<Product> findById(UUID id);
    List<Product> findAll();
    Product save(Product product);
    void deleteById(UUID id);
}

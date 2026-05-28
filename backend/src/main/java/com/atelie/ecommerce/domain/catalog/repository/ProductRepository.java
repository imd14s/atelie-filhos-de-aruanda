package com.atelie.ecommerce.domain.catalog.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.atelie.ecommerce.domain.catalog.model.Product;

public interface ProductRepository {
	Optional<Product> findById(UUID productId);

	List<Product> findAll();

	Product save(Product product);

	void deleteById(UUID productId);

	List<Product> findByCategoryId(UUID categoryId);

	void saveAll(List<Product> products);

	void flush();
}

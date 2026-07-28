package com.atelie.ecommerce.domain.catalog.gateway;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.atelie.ecommerce.domain.catalog.model.Product;

/** Interface de Gateway para persistência de Produtos. */
public interface ProductGateway {

	Product save(Product product);

 List<Product> findAllById(List<UUID> identifiers);

// Método de suporte para a fase de transição (uso de entidades)
 	// TODO: Remover após refatoração completa para modelos de domínio puro
 	com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity save(
 			com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity entity);

 	default com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity saveEntity(
 			com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity entity) {
 		return save(entity);
 	}

 Optional<Product> findById(UUID identifier);

 Optional<com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity> findEntityById(UUID identifier);

 Optional<com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity> findByIdWithLock(UUID identifier);

	void delete(com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity entity);

 void deleteById(UUID identifier);

 boolean existsById(UUID identifier);

	Page<Product> findAll(Pageable pageable);

	Page<Product> findByActiveTrue(Pageable pageable);

	Page<Product> fullTextSearch(String query, Pageable pageable);

	Page<Product> findByCategoryId(UUID categoryId, Pageable pageable);

	Page<Product> findByActiveTrueAndCategoryId(UUID categoryId, Pageable pageable);

	Page<Product> searchAndFilter(String searchTerm, UUID categoryId, BigDecimal minPrice, BigDecimal maxPrice,
			Boolean active, String stockFilter, Pageable pageable);

	Page<com.atelie.ecommerce.domain.catalog.model.ProductVariant> searchAndFilterVariants(String searchTerm, UUID categoryId, String stockFilter, Pageable pageable);

	long count();
}

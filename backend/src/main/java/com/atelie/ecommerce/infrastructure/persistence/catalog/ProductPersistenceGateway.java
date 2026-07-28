package com.atelie.ecommerce.infrastructure.persistence.catalog;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import com.atelie.ecommerce.domain.catalog.gateway.ProductGateway;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.mapper.ProductPersistenceMapper;

/** Implementação SQL/JPA do Gateway de Produtos. */
@Component
@RequiredArgsConstructor
@Slf4j
public class ProductPersistenceGateway implements ProductGateway {

	private final JpaProductRepository repository;
	private final com.atelie.ecommerce.infrastructure.persistence.product.JpaProductVariantRepository variantRepository;
	private final ProductPersistenceMapper mapper;

	@Override
	public Product save(Product product) {
		ProductEntity entity = mapper.toEntity(product);
		return mapper.toDomain(repository.save(entity));
	}

	@Override
	public ProductEntity save(ProductEntity entity) {
		return repository.save(entity);
	}

	@Override
	public List<Product> findAllById(List<UUID> identifiers) {
		return repository.findAllById(identifiers).stream().map(mapper::toDomain).toList();
	}

	@Override
	public Optional<Product> findById(UUID productId) {
		return repository.findById(productId).map(mapper::toDomain);
	}

	@Override
	public Optional<ProductEntity> findEntityById(UUID productId) {
		return repository.findById(productId);
	}

	@Override
	public Optional<ProductEntity> findByIdWithLock(UUID productId) {
		return repository.findByIdWithLock(productId);
	}

	@Override
	public void delete(ProductEntity entity) {
		repository.delete(entity);
	}

	@Override
	public void deleteById(UUID productId) {
		repository.deleteById(productId);
	}

	@Override
	public boolean existsById(UUID productId) {
		return repository.existsById(productId);
	}

	@Override
	public Page<Product> findAll(Pageable pageable) {
		return repository.findAll(pageable).map(mapper::toDomain);
	}

	@Override
	public Page<Product> findByActiveTrue(Pageable pageable) {
		return repository.findByActiveTrue(pageable).map(mapper::toDomain);
	}

	@Override
	public Page<Product> fullTextSearch(String query, Pageable pageable) {
		// Busca determinística por token (título da variante + cor + tamanho),
		// acento-insensível e tolerante a plural. Substitui a antiga native
		// to_tsvector, que era frágil ao dialeto do banco.
		return repository
				.findAll(com.atelie.ecommerce.infrastructure.persistence.product.ProductSpecification
						.storefrontSearch(query, null), pageable)
				.map(mapper::toDomain);
	}

	@Override
	public Page<Product> findByCategoryId(UUID categoryId, Pageable pageable) {
		return repository.findByCategoryId(categoryId, pageable).map(mapper::toDomain);
	}

	@Override
	public Page<Product> searchAndFilter(String searchTerm, UUID categoryId, BigDecimal minPrice, BigDecimal maxPrice,
			Boolean active, String stockFilter, Pageable pageable) {
		return repository
				.findAll(com.atelie.ecommerce.infrastructure.persistence.product.ProductSpecification
						.filterProducts(searchTerm, categoryId, stockFilter, active), pageable)
				.map(mapper::toDomain);
	}

	@Override
	public Page<Product> findByActiveTrueAndCategoryId(UUID categoryId, Pageable pageable) {
		return repository.findByActiveTrueAndCategoryId(categoryId, pageable).map(mapper::toDomain);
	}

	@Override
	public Page<com.atelie.ecommerce.domain.catalog.model.ProductVariant> searchAndFilterVariants(String searchTerm,
			UUID categoryId, String stockFilter, Pageable pageable) {
		return variantRepository.findAll(com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantSpecification
				.filterVariants(searchTerm, categoryId, stockFilter), pageable).map(mapper::toDomainVariant);
	}

	@Override
	public long count() {
		return repository.count();
	}
}

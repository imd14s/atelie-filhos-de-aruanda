package com.atelie.ecommerce.infrastructure.persistence.product.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.repository.ProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.mapper.ProductPersistenceMapper;

@Component
@RequiredArgsConstructor
public class JpaProductRepositoryAdapter implements ProductRepository {

	private final JpaProductRepository jpaProductRepository;
	private final ProductPersistenceMapper mapper;

	@Override
	public Optional<Product> findById(UUID productId) {
		return jpaProductRepository.findById(productId).map(mapper::toDomain);
	}

	@Override
	public List<Product> findAll() {
		return jpaProductRepository.findAll().stream().map(mapper::toDomain).collect(Collectors.toList());
	}

	@Override
	public Product save(Product product) {
		ProductEntity entity = mapper.toEntity(product);
		return mapper.toDomain(jpaProductRepository.save(entity));
	}

	@Override
	public void deleteById(UUID productId) {
		jpaProductRepository.deleteById(productId);
	}

	@Override
	public List<Product> findByCategoryId(UUID categoryId) {
		return jpaProductRepository.findByCategoryId(categoryId).stream().map(mapper::toDomain).collect(Collectors.toList());
	}

	@Override
	public void saveAll(List<Product> products) {
		List<ProductEntity> entities = products.stream().map(mapper::toEntity).collect(Collectors.toList());
		jpaProductRepository.saveAll(entities);
	}

	@Override
	public void flush() {
		jpaProductRepository.flush();
	}
}

package com.atelie.ecommerce.infrastructure.persistence.catalog;

import com.atelie.ecommerce.domain.catalog.gateway.ProductGateway;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.mapper.ProductPersistenceMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Implementação SQL/JPA do Gateway de Produtos.
 */
@Component
@RequiredArgsConstructor
public class ProductPersistenceGateway implements ProductGateway {

    private final JpaProductRepository repository;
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
    public List<Product> findAllById(List<UUID> ids) {
        return repository.findAllById(ids).stream()
                .map(mapper::toDomain)
                .toList();
    }
 
    @Override
    public Optional<Product> findById(UUID id) {
        return repository.findById(id).map(mapper::toDomain);
    }

    @Override
    public Optional<ProductEntity> findEntityById(UUID id) {
        return repository.findById(id);
    }

    @Override
    public Optional<ProductEntity> findByIdWithLock(UUID id) {
        return repository.findByIdWithLock(id);
    }

    @Override
    public void delete(ProductEntity entity) {
        repository.delete(entity);
    }

    @Override
    public void deleteById(UUID id) {
        repository.deleteById(id);
    }

    @Override
    public boolean existsById(UUID id) {
        return repository.existsById(id);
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
        return repository.fullTextSearch(query, pageable).map(mapper::toDomain);
    }

    @Override
    public Page<Product> findByCategory_Id(UUID categoryId, Pageable pageable) {
        return repository.findByCategory_Id(categoryId, pageable).map(mapper::toDomain);
    }

    @Override
    public Page<Product> findByMarketplaces_CodeAndActiveTrue(String code, Pageable pageable) {
        return repository.findByMarketplaces_CodeAndActiveTrue(code, pageable).map(mapper::toDomain);
    }

    @Override
    public Page<Product> findByMarketplaces_CodeAndCategory_IdAndActiveTrue(String code, UUID categoryId, Pageable pageable) {
        return repository.findByMarketplaces_CodeAndCategory_IdAndActiveTrue(code, categoryId, pageable).map(mapper::toDomain);
    }

    @Override
    public Page<Product> searchAndFilter(String searchTerm, UUID categoryId, BigDecimal minPrice, BigDecimal maxPrice, Boolean active, Pageable pageable) {
        if (searchTerm != null && !searchTerm.isBlank()) {
            return fullTextSearch(searchTerm, pageable);
        }
        if (categoryId != null) {
            return findByCategory_Id(categoryId, pageable);
        }
        return findAll(pageable);
    }

    @Override
    public long count() {
        return repository.count();
    }
}

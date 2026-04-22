package com.atelie.ecommerce.infrastructure.persistence.catalog;


import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;
import com.atelie.ecommerce.domain.catalog.gateway.CategoryGateway;
import com.atelie.ecommerce.domain.catalog.model.Category;
import com.atelie.ecommerce.infrastructure.persistence.category.JpaCategoryRepository;
import com.atelie.ecommerce.infrastructure.persistence.category.mapper.CategoryPersistenceMapper;
import lombok.RequiredArgsConstructor;
/**
 * Gateway de persistência para categorias utilizando JPA.
 */
@Component
@RequiredArgsConstructor
public class CategoryPersistenceGateway implements CategoryGateway {

    private final JpaCategoryRepository repository;
    private final CategoryPersistenceMapper mapper;

    @Override
    public Category save(Category category) {
        return mapper.toDomain(repository.save(mapper.toEntity(category)));
    }

    @Override
    public Optional<Category> findById(UUID categoryId) {
        return repository.findById(categoryId).map(mapper::toDomain);
    }

    @Override
    public Optional<Category> findByName(String name) {
        return repository.findByNameIgnoreCase(name).map(mapper::toDomain);
    }

    @Override
    public List<Category> findAll() {
        return mapper.toDomainList(repository.findAll());
    }

    @Override
    public void deleteById(UUID categoryId) {
        repository.deleteById(categoryId);
    }

    @Override
    public boolean existsById(UUID categoryId) {
        return repository.existsById(categoryId);
    }
}

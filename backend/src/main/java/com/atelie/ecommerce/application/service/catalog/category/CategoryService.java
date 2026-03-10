package com.atelie.ecommerce.application.service.catalog.category;

import com.atelie.ecommerce.api.catalog.category.dto.CategoryResponse;
import com.atelie.ecommerce.api.catalog.category.dto.CreateCategoryRequest;
import com.atelie.ecommerce.api.common.exception.DuplicateResourceException;
import com.atelie.ecommerce.infrastructure.persistence.category.CategoryRepository;
import com.atelie.ecommerce.infrastructure.persistence.category.CategoryEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@lombok.RequiredArgsConstructor
public class CategoryService {
    private final CategoryRepository repository;
    private final ProductRepository productRepository;

    @CacheEvict(value = "categories", allEntries = true)
    public CategoryResponse create(CreateCategoryRequest request) {
        // Validar se já existe categoria com o mesmo nome
        if (repository.existsByNameIgnoreCase(request.getName())) {
            throw new DuplicateResourceException(
                    "Já existe uma categoria com o nome '" + request.getName() + "'");
        }

        CategoryEntity entity = new CategoryEntity();
        entity.setId(UUID.randomUUID());
        entity.setName(request.getName());
        entity.setActive(request.getActive() != null ? request.getActive() : true);

        repository.save(entity);

        return new CategoryResponse(entity.getId(), entity.getName(), entity.getActive());
    }

    @Cacheable("categories")
    public List<CategoryResponse> list() {
        return repository.findAll().stream()
                .map(c -> new CategoryResponse(c.getId(), c.getName(), c.getActive()))
                .toList();
    }

    @CacheEvict(value = "categories", allEntries = true)
    @Transactional
    public void delete(UUID id) {
        CategoryEntity category = repository.findById(id)
                .orElseThrow(() -> new com.atelie.ecommerce.api.common.exception.NotFoundException("Categoria não encontrada."));

        // Se houver produtos vinculados (ativos ou deletados), move para 'Outros'
        List<ProductEntity> allProducts = productRepository.findByCategory_Id(id);
        if (!allProducts.isEmpty()) {
            CategoryEntity othersCategory = repository.findByNameIgnoreCase("Outros")
                    .orElseGet(() -> {
                        CategoryEntity newCat = new CategoryEntity();
                        newCat.setId(UUID.randomUUID());
                        newCat.setName("Outros");
                        newCat.setActive(true);
                        return repository.save(newCat);
                    });

            allProducts.forEach(p -> p.setCategory(othersCategory));
            productRepository.saveAll(allProducts);
        }

        try {
            repository.delete(category);
        } catch (org.springframework.dao.DataIntegrityViolationException e) {
            throw new com.atelie.ecommerce.api.common.exception.DuplicateResourceException(
                    "Não foi possível excluir a categoria mesmo após tentativa de migração. Verifique restrições de integridade.");
        }
    }
}

package com.atelie.ecommerce.application.service.catalog.category;

import com.atelie.ecommerce.api.catalog.category.dto.CategoryResponse;
import com.atelie.ecommerce.api.catalog.category.dto.CreateCategoryRequest;
import com.atelie.ecommerce.api.common.exception.DuplicateResourceException;
import com.atelie.ecommerce.infrastructure.persistence.category.JpaCategoryRepository;
import com.atelie.ecommerce.infrastructure.persistence.category.CategoryEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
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
    private final JpaCategoryRepository repository;
    private final JpaProductRepository productRepository;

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
                .collect(java.util.stream.Collectors.toList());
    }

    @CacheEvict(value = "categories", allEntries = true)
    @Transactional
    public void delete(UUID id) {
        CategoryEntity category = repository.findById(id)
                .orElseThrow(() -> new com.atelie.ecommerce.api.common.exception.NotFoundException("Categoria não encontrada."));

        // Se for a própria categoria 'Outros', não permite deletar para manter a integridade do sistema
        if ("Outros".equalsIgnoreCase(category.getName())) {
            throw new com.atelie.ecommerce.api.common.exception.BusinessException("A categoria padrão 'Outros' não pode ser excluída.");
        }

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
            productRepository.flush(); // Garante a atualização antes da deleção da categoria
        }

        try {
            repository.delete(category);
            repository.flush();
        } catch (org.springframework.dao.DataIntegrityViolationException e) {
            throw new com.atelie.ecommerce.api.common.exception.BusinessException(
                    "Não foi possível excluir a categoria: existem restrições de integridade pendentes.");
        }
    }

    @CacheEvict(value = "categories", allEntries = true)
    @Transactional
    public CategoryResponse update(UUID id, CreateCategoryRequest request) {
        CategoryEntity entity = repository.findById(id)
                .orElseThrow(() -> new com.atelie.ecommerce.api.common.exception.NotFoundException("Categoria não encontrada."));

        // Validar nome duplicado (se mudou o nome)
        if (!entity.getName().equalsIgnoreCase(request.getName()) && repository.existsByNameIgnoreCase(request.getName())) {
            throw new DuplicateResourceException(
                    "Já existe uma categoria com o nome '" + request.getName() + "'");
        }

        entity.setName(request.getName());
        if (request.getActive() != null) {
            entity.setActive(request.getActive());
        }

        repository.save(entity);
        return new CategoryResponse(entity.getId(), entity.getName(), entity.getActive());
    }
}

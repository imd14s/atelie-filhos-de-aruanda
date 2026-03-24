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
    public com.atelie.ecommerce.domain.catalog.model.Category create(CreateCategoryRequest request) {
        // Validar se já existe categoria com o mesmo nome
        if (repository.existsByNameIgnoreCase(request.getName())) {
            throw new DuplicateResourceException(
                    "Já existe uma categoria com o nome '" + request.getName() + "'");
        }

        CategoryEntity entity = new CategoryEntity(
                request.getName(),
                request.getActive() != null ? request.getActive() : true
        );
        entity.setSlug(generateSlug(request.getName()));

        entity = repository.save(entity);

        return mapToDomain(entity);
    }

    @Cacheable("categories")
    public List<com.atelie.ecommerce.domain.catalog.model.Category> list() {
        return repository.findAll().stream()
                .map(this::mapToDomain)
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
                        CategoryEntity newCat = new CategoryEntity("Outros", true);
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
    public com.atelie.ecommerce.domain.catalog.model.Category update(UUID id, CreateCategoryRequest request) {
        CategoryEntity entity = repository.findById(id)
                .orElseThrow(() -> new com.atelie.ecommerce.api.common.exception.NotFoundException("Categoria não encontrada."));

        // Validar nome duplicado (se mudou o nome)
        if (!entity.getName().equalsIgnoreCase(request.getName()) && repository.existsByNameIgnoreCase(request.getName())) {
            throw new DuplicateResourceException(
                    "Já existe uma categoria com o nome '" + request.getName() + "'");
        }

        entity.setName(request.getName());
        entity.setSlug(generateSlug(request.getName()));
        if (request.getActive() != null) {
            entity.setActive(request.getActive());
        }
        entity.setUpdatedAt(java.time.LocalDateTime.now());

        entity = repository.save(entity);
        return mapToDomain(entity);
    }

    private com.atelie.ecommerce.domain.catalog.model.Category mapToDomain(CategoryEntity entity) {
        return com.atelie.ecommerce.domain.catalog.model.Category.builder()
                .id(entity.getId())
                .name(entity.getName())
                .slug(entity.getSlug())
                .active(entity.getActive())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }

    private String generateSlug(String name) {
        if (name == null) return null;
        return name.toLowerCase()
                .replaceAll("[^a-z0-9\\s]", "")
                .replaceAll("\\s+", "-")
                .replaceAll("-+", "-")
                .trim();
    }
}

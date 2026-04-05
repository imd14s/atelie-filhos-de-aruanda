package com.atelie.ecommerce.application.service.catalog.category;

import com.atelie.ecommerce.domain.catalog.category.dto.CreateCategoryRequest;
import com.atelie.ecommerce.domain.exception.DuplicateResourceException;
import com.atelie.ecommerce.infrastructure.persistence.category.JpaCategoryRepository;
import com.atelie.ecommerce.infrastructure.persistence.category.CategoryEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
@lombok.RequiredArgsConstructor
public class CategoryService {
    
    private static final Pattern XSS_PATTERN = Pattern.compile(
        "<[^>]*>|script|javascript|onerror|onload|onclick",
        Pattern.CASE_INSENSITIVE
    );
    
    private static final Pattern SQL_INJECTION_PATTERN = Pattern.compile(
        "(\\b(SELECT|INSERT|UPDATE|DELETE|DROP|UNION|ALTER|CREATE|TRUNCATE)\\b|;|--|\\bxp_\\b)",
        Pattern.CASE_INSENSITIVE
    );
    
    private final JpaCategoryRepository repository;
    private final JpaProductRepository productRepository;

    @CacheEvict(value = "categories", allEntries = true)
    public com.atelie.ecommerce.domain.catalog.model.Category create(CreateCategoryRequest request) {
        // Validar entrada para segurança
        validateCategoryName(request.name());
        
        if (repository.existsByNameIgnoreCase(request.name())) {
            throw new DuplicateResourceException(
                    "Já existe uma categoria com o nome '" + request.name() + "'");
        }

        CategoryEntity entity = new CategoryEntity(
                request.name(),
                request.active() != null ? request.active() : true
        );

        entity = repository.save(entity);

        return mapToDomain(entity);
    }
    
    private void validateCategoryName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("O nome da categoria é obrigatório");
        }
        
        if (name.length() < 1 || name.length() > 100) {
            throw new IllegalArgumentException("O nome deve ter entre 1 e 100 caracteres");
        }
        
        // Verificação de XSS
        if (XSS_PATTERN.matcher(name).find()) {
            throw new IllegalArgumentException("Nome contém caracteres inválidos (XSS detectada)");
        }
        
        // Verificação de SQL Injection
        if (SQL_INJECTION_PATTERN.matcher(name).find()) {
            throw new IllegalArgumentException("Nome contém caracteres inválidos (SQL Injection detectada)");
        }
    }

    @Cacheable("categories")
    public List<com.atelie.ecommerce.domain.catalog.model.Category> list() {
        return repository.findAll().stream()
                .map(this::mapToDomain)
                .collect(java.util.stream.Collectors.toList());
    }

    public Page<com.atelie.ecommerce.domain.catalog.model.Category> list(Pageable pageable) {
        return repository.findAll(pageable)
                .map(this::mapToDomain);
    }

    public com.atelie.ecommerce.domain.catalog.model.Category findById(UUID id) {
        CategoryEntity entity = repository.findById(id)
                .orElseThrow(() -> new com.atelie.ecommerce.domain.exception.NotFoundException("Categoria não encontrada."));
        return mapToDomain(entity);
    }

    @CacheEvict(value = "categories", allEntries = true)
    @Transactional
    public void delete(UUID id) {
        CategoryEntity category = repository.findById(id)
                .orElseThrow(() -> new com.atelie.ecommerce.domain.exception.NotFoundException("Categoria não encontrada."));

        // Se for a própria categoria 'Outros', não permite deletar para manter a integridade do sistema
        if ("Outros".equalsIgnoreCase(category.getName())) {
            throw new com.atelie.ecommerce.domain.exception.BusinessException("A categoria padrão 'Outros' não pode ser excluída.");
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
            throw new com.atelie.ecommerce.domain.exception.BusinessException(
                    "Não foi possível excluir a categoria: existem restrições de integridade pendentes.");
        }
    }

    @CacheEvict(value = "categories", allEntries = true)
    @Transactional
    public com.atelie.ecommerce.domain.catalog.model.Category update(UUID id, CreateCategoryRequest request) {
        CategoryEntity entity = repository.findById(id)
                .orElseThrow(() -> new com.atelie.ecommerce.domain.exception.NotFoundException("Categoria não encontrada."));

        // Validar nome duplicado (se mudou o nome)
        if (!entity.getName().equalsIgnoreCase(request.name()) && repository.existsByNameIgnoreCase(request.name())) {
            throw new DuplicateResourceException(
                    "Já existe uma categoria com o nome '" + request.name() + "'");
        }

        entity.setName(request.name());
        if (request.active() != null) {
            entity.setActive(request.active());
        }
        entity.setUpdatedAt(java.time.LocalDateTime.now());

        entity = repository.save(entity);
        return mapToDomain(entity);
    }

    private com.atelie.ecommerce.domain.catalog.model.Category mapToDomain(CategoryEntity entity) {
        return com.atelie.ecommerce.domain.catalog.model.Category.builder()
                .id(entity.getId())
                .name(entity.getName())
                .active(entity.getActive())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }

}

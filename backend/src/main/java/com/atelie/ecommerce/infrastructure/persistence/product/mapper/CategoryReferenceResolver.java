package com.atelie.ecommerce.infrastructure.persistence.product.mapper;

import java.util.UUID;

import jakarta.persistence.EntityManager;

import org.springframework.stereotype.Component;

import com.atelie.ecommerce.infrastructure.persistence.category.CategoryEntity;

@Component
public class CategoryReferenceResolver {

private final EntityManager entityManager;

public CategoryReferenceResolver(EntityManager entityManager) {
this.entityManager = entityManager;
}

public CategoryEntity resolveCategoryId(UUID categoryId) {
if (categoryId == null) {
return null;
}
return entityManager.getReference(CategoryEntity.class, categoryId);
}
}

package com.atelie.ecommerce.infrastructure.persistence.category.mapper;

import java.util.List;

import org.mapstruct.Mapper;

import com.atelie.ecommerce.domain.catalog.model.Category;
import com.atelie.ecommerce.infrastructure.persistence.category.CategoryEntity;

@Mapper(componentModel = "spring")
public interface CategoryPersistenceMapper {

    Category toDomain(CategoryEntity entity);

    CategoryEntity toEntity(Category domain);

    List<Category> toDomainList(List<CategoryEntity> entities);
}

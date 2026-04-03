package com.atelie.ecommerce.infrastructure.persistence.category.mapper;

import com.atelie.ecommerce.domain.catalog.model.Category;
import com.atelie.ecommerce.infrastructure.persistence.category.CategoryEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface CategoryPersistenceMapper {

    Category toDomain(CategoryEntity entity);

    CategoryEntity toEntity(Category domain);

    List<Category> toDomainList(List<CategoryEntity> entities);
}

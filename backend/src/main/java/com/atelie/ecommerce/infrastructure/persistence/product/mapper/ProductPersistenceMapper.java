package com.atelie.ecommerce.infrastructure.persistence.product.mapper;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.springframework.data.domain.Page;

import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.model.ProductMedia;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.infrastructure.persistence.category.CategoryEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductMediaEntity;

@Mapper(componentModel = "spring")
public interface ProductPersistenceMapper {

@Mapping(target = "categoryId", source = "category.id")
@Mapping(target = "stock", expression = "java(entity.calculateTotalStock())")
@Mapping(target = "media", source = "media", qualifiedByName = "mapMediaToDomain")
@Mapping(target = "variants", expression = "java(toDomainVariants(entity.getVariants()))")
Product toDomain(ProductEntity entity);

@Mapping(target = "category", source = "categoryId", qualifiedByName = "resolveCategory")
@Mapping(target = "variants", ignore = true)
@Mapping(target = "media", ignore = true)
ProductEntity toEntity(Product product);

@Named("resolveCategory")
default CategoryEntity resolveCategory(UUID categoryId) {
if (categoryId == null) {
return null;
}
CategoryEntity category = new CategoryEntity();
category.setId(categoryId);
return category;
}

	@Mapping(target = "productId", source = "product.id")
	@Mapping(target = "media", source = "media", qualifiedByName = "mapMediaToDomain")
	// "variantId" e apelido do builder para o mesmo campo "id" (ja mapeado).
	@Mapping(target = "variantId", ignore = true)
	ProductVariant toDomainVariant(ProductVariantEntity entity);

	@Mapping(target = "product", ignore = true)
	@Mapping(target = "media", ignore = true)
	ProductVariantEntity toEntityVariant(ProductVariant domain);

	@Named("mapMediaToDomain")
	default List<ProductMedia> mapMediaToDomain(java.util.Collection<ProductMediaEntity> entities) {
		if (entities == null)
			return new ArrayList<>();
		return entities.stream()
            .map(mediaEntity -> ProductMedia.builder().url(mediaEntity.getUrl()).type(mediaEntity.getType()).isMain(mediaEntity.getIsCover()).build())
				.collect(Collectors.toList());
	}

	List<ProductVariant> toDomainVariants(List<ProductVariantEntity> entities);

	default Page<ProductVariant> toDomainVariantsPage(Page<ProductVariantEntity> entities) {
		if (entities == null)
			return Page.empty();
		return entities.map(this::toDomainVariant);
	}
}

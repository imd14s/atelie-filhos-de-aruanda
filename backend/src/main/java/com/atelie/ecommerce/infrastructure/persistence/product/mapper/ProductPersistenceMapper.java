package com.atelie.ecommerce.infrastructure.persistence.product.mapper;

import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.model.ProductMedia;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductMediaEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 *Mapper para conversão entre Entidades JPA e Modelos de Domínio do Catálogo.
 * No Ateliê Filhos de Aruanda, seguimos a Clean Architecture rigorosamente.
 */
@Mapper(componentModel = "spring")
public interface ProductPersistenceMapper {

    @Mapping(target = "categoryId", source = "categoryId")
    @Mapping(target = "stockQuantity", expression = "java(entity.calculateTotalStockQuantity())")
    @Mapping(target = "discountPercentage", expression = "java(entity.getDiscountPercentage())")
    @Mapping(target = "media", source = "media", qualifiedByName = "mapMediaToDomain")
    Product toDomain(ProductEntity entity);

    @Mapping(target = "productId", source = "product.id")
    @Mapping(target = "media", source = "media", qualifiedByName = "mapMediaToDomain")
    ProductVariant toDomainVariant(ProductVariantEntity entity);

    @Named("mapMediaToDomain")
    default List<ProductMedia> mapMediaToDomain(java.util.Collection<ProductMediaEntity> entities) {
        if (entities == null) return new ArrayList<>();
        return entities.stream()
                .map(m -> ProductMedia.builder()
                        .url(m.getUrl())
                        .type(m.getType())
                        .isMain(m.getIsCover())
                        .build())
                .collect(Collectors.toList());
    }

    List<ProductVariant> toDomainVariants(List<ProductVariantEntity> entities);
}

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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import com.atelie.ecommerce.infrastructure.persistence.service.model.ServiceProviderEntity;
import java.util.UUID;
import java.util.Set;
import java.util.HashSet;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Mapper(componentModel = "spring")
public interface ProductPersistenceMapper {

    @Mapping(target = "categoryId", source = "category.id")
    @Mapping(target = "stockQuantity", expression = "java(entity.calculateTotalStockQuantity())")
    @Mapping(target = "media", source = "media", qualifiedByName = "mapMediaToDomain")
    @Mapping(target = "discountPercentage", ignore = true)
    @Mapping(target = "marketplaces", source = "marketplaces", qualifiedByName = "mapMarketplacesToIds")
    @Mapping(target = "lastNotifiedPrice", source = "lastNotifiedPrice")
    Product toDomain(ProductEntity entity);

    @Mapping(target = "category", ignore = true)
    @Mapping(target = "variants", ignore = true) 
    @Mapping(target = "media", ignore = true)
    @Mapping(target = "marketplaces", ignore = true)
    @Mapping(target = "lastNotifiedPrice", ignore = true)
    ProductEntity toEntity(Product product);

    @Mapping(target = "productId", source = "product.id")
    @Mapping(target = "media", source = "media", qualifiedByName = "mapMediaToDomain")
    ProductVariant toDomainVariant(ProductVariantEntity entity);

    @Mapping(target = "product", ignore = true)
    @Mapping(target = "media", ignore = true)
    ProductVariantEntity toEntityVariant(ProductVariant domain);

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

    default Page<ProductVariant> toDomainVariantsPage(Page<ProductVariantEntity> entities) {
        if (entities == null) return Page.empty();
        return entities.map(this::toDomainVariant);
    }

    @Named("mapMarketplacesToIds")
    default Set<UUID> mapMarketplacesToIds(Set<ServiceProviderEntity> marketplaces) {
        if (marketplaces == null) return new HashSet<>();
        return marketplaces.stream()
                .map(ServiceProviderEntity::getId)
                .collect(Collectors.toSet());
    }
}

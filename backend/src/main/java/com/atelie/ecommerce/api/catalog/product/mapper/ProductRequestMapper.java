package com.atelie.ecommerce.api.catalog.product.mapper;

import com.atelie.ecommerce.api.catalog.product.dto.ProductCreateRequest;
import com.atelie.ecommerce.api.catalog.product.dto.ProductUpdateRequest;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.domain.catalog.model.ProductMedia;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Component
public class ProductRequestMapper {

    public Product toDomain(ProductCreateRequest request) {
        if (request == null) return null;
        var firstVariant = (request.getVariants() != null && !request.getVariants().isEmpty()) 
            ? request.getVariants().get(0) : null;

        return Product.builder()
            .name(firstVariant != null ? firstVariant.name() : "Produto sem título")
            .description(firstVariant != null ? firstVariant.description() : "")
            .price(firstVariant != null ? firstVariant.price() : BigDecimal.ZERO)
            .originalPrice(firstVariant != null ? firstVariant.originalPrice() : BigDecimal.ZERO)
            .categoryId(request.getCategoryId())
            .active(request.getActive() != null ? request.getActive() : true)
            .weight(firstVariant != null && firstVariant.weight() != null ? firstVariant.weight() : BigDecimal.ZERO)
            .height(firstVariant != null && firstVariant.height() != null ? firstVariant.height() : BigDecimal.ZERO)
            .width(firstVariant != null && firstVariant.width() != null ? firstVariant.width() : BigDecimal.ZERO)
            .length(firstVariant != null && firstVariant.length() != null ? firstVariant.length() : BigDecimal.ZERO)
            .marketplaceIds(request.getMarketplaceIds() != null ? request.getMarketplaceIds() : new ArrayList<>())
            .parentVariantId(request.getParentVariantId())
            .alertEnabled(request.getAlertEnabled() != null ? request.getAlertEnabled() : false)
            .variants(mapCreateVariantsToDomain(request.getVariants()))
            .imageUrl(firstVariant != null ? firstVariant.imageUrl() : null)
            .build();
    }

    public Product toDomain(ProductUpdateRequest request) {
        if (request == null) return null;
        var firstVariant = (request.getVariants() != null && !request.getVariants().isEmpty()) 
            ? request.getVariants().get(0) : null;

        return Product.builder()
            .name(firstVariant != null ? firstVariant.name() : "Produto sem título")
            .description(firstVariant != null ? firstVariant.description() : "")
            .price(firstVariant != null ? firstVariant.price() : BigDecimal.ZERO)
            .originalPrice(firstVariant != null ? firstVariant.originalPrice() : BigDecimal.ZERO)
            .categoryId(request.getCategoryId())
            .active(request.getActive() != null ? request.getActive() : true)
            .weight(firstVariant != null && firstVariant.weight() != null ? firstVariant.weight() : BigDecimal.ZERO)
            .height(firstVariant != null && firstVariant.height() != null ? firstVariant.height() : BigDecimal.ZERO)
            .width(firstVariant != null && firstVariant.width() != null ? firstVariant.width() : BigDecimal.ZERO)
            .length(firstVariant != null && firstVariant.length() != null ? firstVariant.length() : BigDecimal.ZERO)
            .marketplaceIds(request.getMarketplaceIds() != null ? request.getMarketplaceIds() : new ArrayList<>())
            .parentVariantId(request.getParentVariantId())
            .alertEnabled(request.getAlertEnabled() != null ? request.getAlertEnabled() : false)
            .variants(mapUpdateVariantsToDomain(request.getVariants()))
            .imageUrl(firstVariant != null ? firstVariant.imageUrl() : null)
            .build();
    }

    private List<ProductVariant> mapCreateVariantsToDomain(List<ProductCreateRequest.VariantRequest> variantRequests) {
        if (variantRequests == null) return new ArrayList<>();
        return variantRequests.stream().map(v -> ProductVariant.builder()
            .id(v.id())
            .sku(v.sku())
            .name(v.name())
            .description(v.description())
            .price(v.price())
            .originalPrice(v.originalPrice())
            .stockQuantity(v.stock())
            .weight(v.weight())
            .height(v.height())
            .width(v.width())
            .length(v.length())
            .color(v.color())
            .size(v.size())
            .imageUrl(v.imageUrl())
            .isMain(v.isMain())
            .media(v.media() != null ? v.media().stream()
                .map(m -> ProductMedia.builder()
                    .url(m.url())
                    .type(m.type())
                    .isMain(m.isMain())
                    .build())
                .collect(Collectors.toList()) : new ArrayList<>())
            .build()).collect(Collectors.toList());
    }

    private List<ProductVariant> mapUpdateVariantsToDomain(List<ProductUpdateRequest.VariantRequest> variantRequests) {
        if (variantRequests == null) return new ArrayList<>();
        return variantRequests.stream().map(v -> ProductVariant.builder()
            .id(v.id())
            .sku(v.sku())
            .name(v.name())
            .description(v.description())
            .price(v.price())
            .originalPrice(v.originalPrice())
            .stockQuantity(v.stock())
            .weight(v.weight())
            .height(v.height())
            .width(v.width())
            .length(v.length())
            .color(v.color())
            .size(v.size())
            .imageUrl(v.imageUrl())
            .isMain(v.isMain())
            .media(v.media() != null ? v.media().stream()
                .map(m -> ProductMedia.builder()
                    .url(m.url())
                    .type(m.type())
                    .isMain(m.isMain())
                    .build())
                .collect(Collectors.toList()) : new ArrayList<>())
            .build()).collect(Collectors.toList());
    }
}

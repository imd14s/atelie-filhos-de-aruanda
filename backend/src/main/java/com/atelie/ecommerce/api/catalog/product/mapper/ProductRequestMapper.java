package com.atelie.ecommerce.api.catalog.product.mapper;

import com.atelie.ecommerce.application.dto.catalog.product.ProductCreateRequest;
import com.atelie.ecommerce.application.dto.catalog.product.ProductUpdateRequest;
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
            .name(firstVariant != null ? firstVariant.getName() : "Produto sem título")
            .description(firstVariant != null ? firstVariant.getDescription() : "")
            .price(firstVariant != null ? firstVariant.getPrice() : BigDecimal.ZERO)
            .originalPrice(firstVariant != null ? firstVariant.getOriginalPrice() : BigDecimal.ZERO)
            .categoryId(request.getCategoryId())
            .active(request.getActive() != null ? request.getActive() : true)
            .weight(firstVariant != null && firstVariant.getWeight() != null ? firstVariant.getWeight() : BigDecimal.ZERO)
            .height(firstVariant != null && firstVariant.getHeight() != null ? firstVariant.getHeight() : BigDecimal.ZERO)
            .width(firstVariant != null && firstVariant.getWidth() != null ? firstVariant.getWidth() : BigDecimal.ZERO)
            .length(firstVariant != null && firstVariant.getLength() != null ? firstVariant.getLength() : BigDecimal.ZERO)
            .parentVariantId(request.getParentVariantId())
            .alertEnabled(request.getAlertEnabled() != null ? request.getAlertEnabled() : false)
            .variants(mapCreateVariantsToDomain(request.getVariants()))
            .imageUrl(firstVariant != null ? firstVariant.getImageUrl() : null)
            .build();
    }

    public Product toDomain(ProductUpdateRequest request) {
        if (request == null) return null;
        var firstVariant = (request.getVariants() != null && !request.getVariants().isEmpty()) 
            ? request.getVariants().get(0) : null;

        return Product.builder()
            .name(firstVariant != null ? firstVariant.getName() : "Produto sem título")
            .description(firstVariant != null ? firstVariant.getDescription() : "")
            .price(firstVariant != null ? firstVariant.getPrice() : BigDecimal.ZERO)
            .originalPrice(firstVariant != null ? firstVariant.getOriginalPrice() : BigDecimal.ZERO)
            .categoryId(request.getCategoryId())
            .active(request.getActive() != null ? request.getActive() : true)
            .weight(firstVariant != null && firstVariant.getWeight() != null ? firstVariant.getWeight() : BigDecimal.ZERO)
            .height(firstVariant != null && firstVariant.getHeight() != null ? firstVariant.getHeight() : BigDecimal.ZERO)
            .width(firstVariant != null && firstVariant.getWidth() != null ? firstVariant.getWidth() : BigDecimal.ZERO)
            .length(firstVariant != null && firstVariant.getLength() != null ? firstVariant.getLength() : BigDecimal.ZERO)
            .parentVariantId(request.getParentVariantId())
            .alertEnabled(request.getAlertEnabled() != null ? request.getAlertEnabled() : false)
            .variants(mapUpdateVariantsToDomain(request.getVariants()))
            .imageUrl(firstVariant != null ? firstVariant.getImageUrl() : null)
            .build();
    }

    private List<ProductVariant> mapCreateVariantsToDomain(List<ProductCreateRequest.VariantRequest> variantRequests) {
        if (variantRequests == null) return new ArrayList<>();
        return variantRequests.stream().map(v -> ProductVariant.builder()
            .id(v.getId())
            .sku(v.getSku())
            .name(v.getName())
            .description(v.getDescription())
            .price(v.getPrice())
            .originalPrice(v.getOriginalPrice())
            .stockQuantity(v.getStock())
            .weight(v.getWeight())
            .height(v.getHeight())
            .width(v.getWidth())
            .length(v.getLength())
            .color(v.getColor())
            .size(v.getSize())
            .imageUrl(v.getImageUrl())
            .isMain(v.getIsMain())
            .media(v.getMedia() != null ? v.getMedia().stream()
                .map(m -> ProductMedia.builder()
                    .url(m.getUrl())
                    .type(m.getType())
                    .isMain(m.getIsMain())
                    .build())
                .collect(Collectors.toList()) : new ArrayList<>())
            .build()).collect(Collectors.toList());
    }

    private List<ProductVariant> mapUpdateVariantsToDomain(List<ProductUpdateRequest.VariantRequest> variantRequests) {
        if (variantRequests == null) return new ArrayList<>();
        return variantRequests.stream().map(v -> ProductVariant.builder()
            .id(v.getId())
            .sku(v.getSku())
            .name(v.getName())
            .description(v.getDescription())
            .price(v.getPrice())
            .originalPrice(v.getOriginalPrice())
            .stockQuantity(v.getStock())
            .weight(v.getWeight())
            .height(v.getHeight())
            .width(v.getWidth())
            .length(v.getLength())
            .color(v.getColor())
            .size(v.getSize())
            .imageUrl(v.getImageUrl())
            .isMain(v.getIsMain())
            .media(v.getMedia() != null ? v.getMedia().stream()
                .map(m -> ProductMedia.builder()
                    .url(m.getUrl())
                    .type(m.getType())
                    .isMain(m.getIsMain())
                    .build())
                .collect(Collectors.toList()) : new ArrayList<>())
            .build()).collect(Collectors.toList());
    }
}

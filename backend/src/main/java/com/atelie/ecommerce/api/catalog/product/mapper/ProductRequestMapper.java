package com.atelie.ecommerce.api.catalog.product.mapper;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import com.atelie.ecommerce.application.dto.catalog.product.ProductCreateRequest;
import com.atelie.ecommerce.application.dto.catalog.product.ProductUpdateRequest;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.model.ProductMedia;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;



@Component
public class ProductRequestMapper {

    public Product toDomain(ProductCreateRequest request) {
        if (request == null) return null;

        return Product.builder()
            .name(request.getName())
            .description(request.getDescription())
            .price(request.getPrice() != null ? request.getPrice() : BigDecimal.ZERO)
            .originalPrice(request.getOriginalPrice() != null ? request.getOriginalPrice() : BigDecimal.ZERO)
            .categoryId(request.getCategoryId())
            .active(request.getActive() != null ? request.getActive() : true)
            .weight(request.getWeight() != null ? request.getWeight() : BigDecimal.ZERO)
            .height(request.getHeight() != null ? request.getHeight() : BigDecimal.ZERO)
            .width(request.getWidth() != null ? request.getWidth() : BigDecimal.ZERO)
            .length(request.getLength() != null ? request.getLength() : BigDecimal.ZERO)
            .parentVariantId(request.getParentVariantId())
            .alertEnabled(request.getAlertEnabled() != null ? request.getAlertEnabled() : false)
            .variants(mapCreateVariantsToDomain(request.getVariants()))
            .build();
    }

    public Product toDomain(ProductUpdateRequest request) {
        if (request == null) return null;

        return Product.builder()
            .name(request.getName())
            .description(request.getDescription())
            .price(request.getPrice() != null ? request.getPrice() : BigDecimal.ZERO)
            .originalPrice(request.getOriginalPrice() != null ? request.getOriginalPrice() : BigDecimal.ZERO)
            .categoryId(request.getCategoryId())
            .active(request.getActive() != null ? request.getActive() : true)
            .weight(request.getWeight() != null ? request.getWeight() : BigDecimal.ZERO)
            .height(request.getHeight() != null ? request.getHeight() : BigDecimal.ZERO)
            .width(request.getWidth() != null ? request.getWidth() : BigDecimal.ZERO)
            .length(request.getLength() != null ? request.getLength() : BigDecimal.ZERO)
            .parentVariantId(request.getParentVariantId())
            .alertEnabled(request.getAlertEnabled() != null ? request.getAlertEnabled() : false)
            .variants(mapUpdateVariantsToDomain(request.getVariants()))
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
            .stock(v.getStock())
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
                    .mediaUrl(m.getUrl())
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
            .stock(v.getStock())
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
                    .mediaUrl(m.getMediaUrl())
                    .type(m.getType())
                    .isMain(m.getIsMain())
                    .build())
                .collect(Collectors.toList()) : new ArrayList<>())
            .build()).collect(Collectors.toList());
    }
}

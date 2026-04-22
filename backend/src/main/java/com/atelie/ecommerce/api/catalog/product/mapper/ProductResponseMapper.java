package com.atelie.ecommerce.api.catalog.product.mapper;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import com.atelie.ecommerce.application.dto.catalog.product.ProductMediaResponse;
import com.atelie.ecommerce.application.dto.catalog.product.ProductResponse;
import com.atelie.ecommerce.application.dto.catalog.product.ProductVariantResponse;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;



@Component
public class ProductResponseMapper {

    public ProductResponse toResponse(Product product) {
        if (product == null) return null;
        List<String> images = product.getImages() != null ? new ArrayList<>(product.getImages()) : new ArrayList<>();
        
        List<ProductMediaResponse> mediaResponses = product.getMedia() != null && !product.getMedia().isEmpty()
                ? mapDomainMediaToResponse(product.getMedia())
                : buildMediaResponse(product.getImageUrl(), images);

        return ProductResponse.builder()
                .productId(product.getProductId())
                .name(product.getName())
                .description(product.getDescription())
                .price(product.getPrice())
                .originalPrice(product.getOriginalPrice())
                .stock(product.getStock())
                .weight(product.getWeight())
                .height(product.getHeight())
                .width(product.getWidth())
                .length(product.getLength())
                .imageUrl(product.getImageUrl())
                .discountPercentage(product.getDiscountPercentage())
                .categoryId(product.getCategoryId())
                .images(images)
                .media(mediaResponses)
                .variants(product.getVariants() != null ? product.getVariants().stream().map(this::toVariantResponse).collect(Collectors.toList()) : null)
                .active(product.getActive())
                .alertEnabled(product.getAlertEnabled())
                .createdAt(product.getCreatedAt())
                .updatedAt(product.getUpdatedAt())
                .parentVariantId(product.getParentVariantId())
                .build();
    }

    public ProductVariantResponse toVariantResponse(ProductVariant variant) {
        if (variant == null) return null;
        List<String> images = variant.getImages() != null ? new ArrayList<>(variant.getImages()) : new ArrayList<>();
        
        List<ProductMediaResponse> mediaResponses = variant.getMedia() != null && !variant.getMedia().isEmpty()
                ? mapDomainMediaToResponse(variant.getMedia())
                : buildMediaResponse(variant.getImageUrl(), images);

        return ProductVariantResponse.builder()
                .variantId(variant.getId())
                .sku(variant.getSku())
                .gtin(variant.getGtin())
                .name(variant.getName())
                .description(variant.getDescription())
                .price(variant.getPrice())
                .originalPrice(variant.getOriginalPrice())
                .stock(variant.getStock())
                .weight(variant.getWeight())
                .height(variant.getHeight())
                .width(variant.getWidth())
                .length(variant.getLength())
                .color(variant.getColor())
                .size(variant.getSize())
                .imageUrl(variant.getImageUrl())
                .images(images)
                .media(mediaResponses)
                .active(variant.getActive())
                .isMain(variant.getIsMain())
                .createdAt(variant.getCreatedAt())
                .updatedAt(variant.getUpdatedAt())
                .build();
    }

    private List<ProductMediaResponse> mapDomainMediaToResponse(List<com.atelie.ecommerce.domain.catalog.model.ProductMedia> mediaList) {
        if (mediaList == null) return new ArrayList<>();
        return mediaList.stream().map(m -> ProductMediaResponse.builder()
                .mediaUrl(m.getUrl())
                .type(m.getType())
                .isMain(m.isMain())
                .build()).collect(Collectors.toList());
    }

    private List<ProductMediaResponse> buildMediaResponse(String mainImageUrl, List<String> images) {
        if (images == null) return new ArrayList<>();
        return images.stream()
                .filter(java.util.Objects::nonNull)
                .map(mediaUrl -> {
                    String type = "IMAGE";
                    String lower = mediaUrl.toLowerCase();
                    if (lower.endsWith(".mp4") || lower.endsWith(".webm") || lower.endsWith(".mov")) {
                        type = "VIDEO";
                    }
                    return ProductMediaResponse.builder()
                            .mediaUrl(mediaUrl)
                            .type(type)
                            .isMain(mediaUrl.equals(mainImageUrl))
                            .build();
                }).collect(Collectors.toList());
    }
}

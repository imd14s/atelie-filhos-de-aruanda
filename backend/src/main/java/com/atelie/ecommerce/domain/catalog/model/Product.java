package com.atelie.ecommerce.domain.catalog.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Product {
    private UUID id;
    private UUID categoryId;
    private Boolean active;
    private Boolean alertEnabled;
    private List<ProductMedia> media;
    private List<ProductVariant> variants;
    private UUID parentVariantId;
    private Integer stock;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public List<String> getImages() {
        if (media == null)
            return java.util.Collections.emptyList();
        return media.stream()
            .filter(mediaItem -> mediaItem != null && !"VIDEO".equals(mediaItem.getType()))
            .map(ProductMedia::getUrl)
            .toList();
    }

    public String getImageUrl() {
        if (media == null || media.isEmpty()) {
            return null;
        }
        return media.stream()
            .filter(mediaItem -> mediaItem != null && mediaItem.isMain())
            .map(ProductMedia::getUrl)
            .findFirst()
            .orElseGet(() -> media.stream()
                .filter(mediaItem -> mediaItem != null)
                .map(ProductMedia::getUrl)
                .findFirst()
                .orElse(null));
    }

    public ProductVariant getMainVariant() {
        if (variants == null || variants.isEmpty()) {
            return null;
        }
        return variants.stream()
            .filter(variant -> variant != null && Boolean.TRUE.equals(variant.getIsMain()))
            .findFirst()
            .orElseGet(() -> variants.get(0));
    }

    public String getTitle() {
        ProductVariant main = getMainVariant();
        return main != null ? main.getTitle() : null;
    }

    public String getDescription() {
        ProductVariant main = getMainVariant();
        return main != null ? main.getDescription() : null;
    }

    public BigDecimal getPrice() {
        ProductVariant main = getMainVariant();
        return main != null ? main.getPrice() : null;
    }

    public BigDecimal getOriginalPrice() {
        ProductVariant main = getMainVariant();
        return main != null ? main.getOriginalPrice() : null;
    }

    public Integer getDiscountPercentage() {
        ProductVariant main = getMainVariant();
        if (main == null) return 0;
        
        BigDecimal price = main.getPrice();
        BigDecimal originalPrice = main.getOriginalPrice();
        
        if (price != null && originalPrice != null && originalPrice.compareTo(BigDecimal.ZERO) > 0) {
            return originalPrice.subtract(price).divide(originalPrice, 2, java.math.RoundingMode.HALF_UP)
                    .multiply(BigDecimal.valueOf(100)).intValue();
        }
        return 0;
    }
}
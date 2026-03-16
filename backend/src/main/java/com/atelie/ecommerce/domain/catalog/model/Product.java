package com.atelie.ecommerce.domain.catalog.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Product {
    private UUID id;
    private String name;
    private String description;
    private String slug;
    private BigDecimal price;
    private BigDecimal originalPrice;
    private UUID categoryId;
    private Boolean active;
    private Boolean deleted;
    private Boolean alertEnabled;
    private List<ProductMedia> media;

    public List<String> getImages() {
        if (media == null) return java.util.Collections.emptyList();
        return media.stream()
                .filter(m -> !"VIDEO".equals(m.getType()))
                .map(ProductMedia::getUrl)
                .toList();
    }
    private List<ProductVariant> variants;
    private List<UUID> marketplaceIds;
    
    // Dimensões e peso (baseados na variante principal ou valores padrão)
    private BigDecimal weight;
    private BigDecimal height;
    private BigDecimal width;
    private BigDecimal length;
    
    private String imageUrl;
    private Integer stockQuantity;
    private UUID parentVariantId;
    private Integer discountPercentage;
    
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Integer getDiscountPercentage() {
        if (price != null && originalPrice != null && originalPrice.compareTo(BigDecimal.ZERO) > 0) {
            return originalPrice.subtract(price)
                    .divide(originalPrice, 2, java.math.RoundingMode.HALF_UP)
                    .multiply(BigDecimal.valueOf(100))
                    .intValue();
        }
        return 0;
    }
}

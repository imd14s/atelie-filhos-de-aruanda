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
public class ProductVariant {
    private UUID id;
    private UUID productId;
    private String sku;
    private String gtin;
    private String title;
    private String slug;
    private String description;
    private BigDecimal price;
    private BigDecimal originalPrice;
    private BigDecimal lastNotifiedPrice;
    private Integer stock;
    private String color;
    private String size;
    private Boolean active;
    private Boolean isMain;
    private String imageUrl;
    private List<ProductMedia> media;
    private BigDecimal weight;
    private BigDecimal height;
    private BigDecimal width;
    private BigDecimal length;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static ProductVariantBuilder builder() {
        return new ProductVariantBuilder();
    }

    public static class ProductVariantBuilder {
        public ProductVariantBuilder variantId(UUID variantId) {
            this.id = variantId;
            return this;
        }
    }

    public List<String> getImages() {
        if (media == null)
            return new java.util.ArrayList<>();
        return media.stream()
            .filter(mediaItem -> mediaItem != null && "IMAGE".equals(mediaItem.getType()))
            .map(ProductMedia::getUrl)
            .collect(java.util.stream.Collectors.toList());
    }

    public void setImages(List<String> urls) {
        if (urls == null) {
            this.media = new java.util.ArrayList<>();
            return;
        }
        this.media = urls.stream()
            .map(url -> ProductMedia.builder().url(url).type("IMAGE").isMain(false).build())
            .collect(java.util.stream.Collectors.toList());
    }
}
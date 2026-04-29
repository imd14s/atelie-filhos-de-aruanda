package com.atelie.ecommerce.application.dto.catalog.product;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import lombok.Builder;
import lombok.Data;

import com.fasterxml.jackson.annotation.JsonProperty;

@Data
@Builder
public class ProductVariantResponse {
    private UUID variantId;
    private UUID productId;

    @JsonProperty("sku")
    private String skuCode;

    @JsonProperty("gtin")
    private String gtin;
    
    private BigDecimal price;
    private BigDecimal originalPrice;

    @JsonProperty("title")
    private String title;

    private String description;

    private Integer stock;
    private String color;
    private String size;
    private String imageUrl;
    private List<String> images;
    private List<ProductMediaResponse> media;
    private BigDecimal weight;
    private BigDecimal height;
    private BigDecimal width;
    private BigDecimal length;
    private Boolean active;
    private Boolean isMain;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static ProductVariantResponseBuilder builder() {
        return new ProductVariantResponseBuilder();
    }

    public static class ProductVariantResponseBuilder {
        public ProductVariantResponseBuilder sku(String sku) {
            this.skuCode = sku;
            return this;
        }

        public ProductVariantResponseBuilder title(String title) {
            this.title = title;
            return this;
        }
    }
}
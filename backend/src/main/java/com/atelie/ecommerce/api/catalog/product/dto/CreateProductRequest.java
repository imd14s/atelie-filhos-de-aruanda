package com.atelie.ecommerce.api.catalog.product.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.Map;

public class CreateProductRequest {

    @NotBlank(message = "name is required")
    @JsonProperty("title")
    private String name;

    @NotBlank(message = "description is required")
    private String description;

    @NotNull(message = "price is required")
    private BigDecimal price;

    private BigDecimal originalPrice;

    @JsonProperty("stock")
    private Integer stockQuantity;

    @NotNull(message = "categoryId is required")
    @JsonProperty("category")
    private UUID categoryId;

    @NotNull(message = "active is required")
    private Boolean active;

    private BigDecimal weight;
    private BigDecimal height;
    private BigDecimal width;
    private BigDecimal length;

    private String imageUrl;
    private List<MediaItem> media;
    private List<VariantRequest> variants;
    private List<UUID> marketplaceIds;
    private UUID parentVariantId;
    private Boolean alertEnabled;

    public CreateProductRequest() {}

    // Getters and Setters
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }

    public BigDecimal getOriginalPrice() { return originalPrice; }
    public void setOriginalPrice(BigDecimal originalPrice) { this.originalPrice = originalPrice; }

    public Integer getStockQuantity() { return stockQuantity; }
    public void setStockQuantity(Integer stockQuantity) { this.stockQuantity = stockQuantity; }

    public UUID getCategoryId() { return categoryId; }
    public void setCategoryId(UUID categoryId) { this.categoryId = categoryId; }

    public Boolean getActive() { return active; }
    public void setActive(Boolean active) { this.active = active; }

    public BigDecimal getWeight() { return weight; }
    public void setWeight(BigDecimal weight) { this.weight = weight; }

    public BigDecimal getHeight() { return height; }
    public void setHeight(BigDecimal height) { this.height = height; }

    public BigDecimal getWidth() { return width; }
    public void setWidth(BigDecimal width) { this.width = width; }

    public BigDecimal getLength() { return length; }
    public void setLength(BigDecimal length) { this.length = length; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public List<MediaItem> getMedia() { return media; }
    public void setMedia(List<MediaItem> media) { this.media = media; }

    public List<VariantRequest> getVariants() { return variants; }
    public void setVariants(List<VariantRequest> variants) { this.variants = variants; }

    public List<UUID> getMarketplaceIds() { return marketplaceIds; }
    public void setMarketplaceIds(List<UUID> marketplaceIds) { this.marketplaceIds = marketplaceIds; }

    public UUID getParentVariantId() { return parentVariantId; }
    public void setParentVariantId(UUID parentVariantId) { this.parentVariantId = parentVariantId; }

    public Boolean getAlertEnabled() { return alertEnabled; }
    public void setAlertEnabled(Boolean alertEnabled) { this.alertEnabled = alertEnabled; }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MediaItem {
        private String url;
        private String type;
        private Boolean isMain;

        public String url() { return url; }
        public String type() { return type; }
        public Boolean isMain() { return isMain != null && isMain; }
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class VariantRequest {
        private UUID id;
        private String sku;
        @JsonProperty("title")
        private String name;
        private String description;
        private java.math.BigDecimal price;
        private java.math.BigDecimal originalPrice;
        private Integer stock;
        private java.math.BigDecimal weight;
        private java.math.BigDecimal height;
        private java.math.BigDecimal width;
        private java.math.BigDecimal length;
        private String color;
        private String size;
        private String imageUrl;
        private java.util.List<MediaItem> media;
        private Boolean isMain;
        
        // Mantendo compatibilidade com código que usa estilo record (accessor methods)
        public UUID id() { return id; }
        public String sku() { return sku; }
        public String name() { return name; }
        public String description() { return description; }
        public java.math.BigDecimal price() { return price; }
        public java.math.BigDecimal originalPrice() { return originalPrice; }
        public Integer stock() { return stock; }
        public java.math.BigDecimal weight() { return weight; }
        public java.math.BigDecimal height() { return height; }
        public java.math.BigDecimal width() { return width; }
        public java.math.BigDecimal length() { return length; }
        public String color() { return color; }
        public String size() { return size; }
        public String imageUrl() { return imageUrl; }
        public java.util.List<MediaItem> media() { return media; }
        public Boolean isMain() { return isMain != null && isMain; }
    }
}

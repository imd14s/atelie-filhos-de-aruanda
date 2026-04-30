package com.atelie.ecommerce.domain.catalog.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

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

    public ProductVariant() {}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getProductId() { return productId; }
    public void setProductId(UUID productId) { this.productId = productId; }
    public String getSku() { return sku; }
    public void setSku(String sku) { this.sku = sku; }
    public String getGtin() { return gtin; }
    public void setGtin(String gtin) { this.gtin = gtin; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getSlug() { return slug; }
    public void setSlug(String slug) { this.slug = slug; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public BigDecimal getOriginalPrice() { return originalPrice; }
    public void setOriginalPrice(BigDecimal originalPrice) { this.originalPrice = originalPrice; }
    public BigDecimal getLastNotifiedPrice() { return lastNotifiedPrice; }
    public void setLastNotifiedPrice(BigDecimal lastNotifiedPrice) { this.lastNotifiedPrice = lastNotifiedPrice; }
    public Integer getStock() { return stock; }
    public void setStock(Integer stock) { this.stock = stock; }
    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }
    public String getSize() { return size; }
    public void setSize(String size) { this.size = size; }
    public Boolean getActive() { return active; }
    public void setActive(Boolean active) { this.active = active; }
    public Boolean getIsMain() { return isMain; }
    public void setIsMain(Boolean isMain) { this.isMain = isMain; }
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
    public List<ProductMedia> getMedia() { return media; }
    public void setMedia(List<ProductMedia> media) { this.media = media; }
    public BigDecimal getWeight() { return weight; }
    public void setWeight(BigDecimal weight) { this.weight = weight; }
    public BigDecimal getHeight() { return height; }
    public void setHeight(BigDecimal height) { this.height = height; }
    public BigDecimal getWidth() { return width; }
    public void setWidth(BigDecimal width) { this.width = width; }
    public BigDecimal getLength() { return length; }
    public void setLength(BigDecimal length) { this.length = length; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public static ProductVariantBuilder builder() {
        return new ProductVariantBuilder();
    }

    public static class ProductVariantBuilder {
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

        public ProductVariantBuilder id(UUID id) { this.id = id; return this; }
        public ProductVariantBuilder variantId(UUID variantId) { this.id = variantId; return this; }
        public ProductVariantBuilder productId(UUID productId) { this.productId = productId; return this; }
        public ProductVariantBuilder sku(String sku) { this.sku = sku; return this; }
        public ProductVariantBuilder gtin(String gtin) { this.gtin = gtin; return this; }
        public ProductVariantBuilder title(String title) { this.title = title; return this; }
        public ProductVariantBuilder name(String name) { this.title = name; return this; }
        public ProductVariantBuilder slug(String slug) { this.slug = slug; return this; }
        public ProductVariantBuilder description(String description) { this.description = description; return this; }
        public ProductVariantBuilder price(BigDecimal price) { this.price = price; return this; }
        public ProductVariantBuilder originalPrice(BigDecimal originalPrice) { this.originalPrice = originalPrice; return this; }
        public ProductVariantBuilder lastNotifiedPrice(BigDecimal lastNotifiedPrice) { this.lastNotifiedPrice = lastNotifiedPrice; return this; }
        public ProductVariantBuilder stock(Integer stock) { this.stock = stock; return this; }
        public ProductVariantBuilder color(String color) { this.color = color; return this; }
        public ProductVariantBuilder size(String size) { this.size = size; return this; }
        public ProductVariantBuilder active(Boolean active) { this.active = active; return this; }
        public ProductVariantBuilder isMain(Boolean isMain) { this.isMain = isMain; return this; }
        public ProductVariantBuilder imageUrl(String imageUrl) { this.imageUrl = imageUrl; return this; }
        public ProductVariantBuilder media(List<ProductMedia> media) { this.media = media; return this; }
        public ProductVariantBuilder weight(BigDecimal weight) { this.weight = weight; return this; }
        public ProductVariantBuilder height(BigDecimal height) { this.height = height; return this; }
        public ProductVariantBuilder width(BigDecimal width) { this.width = width; return this; }
        public ProductVariantBuilder length(BigDecimal length) { this.length = length; return this; }
        public ProductVariantBuilder createdAt(LocalDateTime createdAt) { this.createdAt = createdAt; return this; }
        public ProductVariantBuilder updatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; return this; }

        public ProductVariant build() {
            ProductVariant variant = new ProductVariant();
            variant.setId(id);
            variant.setProductId(productId);
            variant.setSku(sku);
            variant.setGtin(gtin);
            variant.setTitle(title);
            variant.setSlug(slug);
            variant.setDescription(description);
            variant.setPrice(price);
            variant.setOriginalPrice(originalPrice);
            variant.setLastNotifiedPrice(lastNotifiedPrice);
            variant.setStock(stock);
            variant.setColor(color);
            variant.setSize(size);
            variant.setActive(active);
            variant.setIsMain(isMain);
            variant.setImageUrl(imageUrl);
            variant.setMedia(media);
            variant.setWeight(weight);
            variant.setHeight(height);
            variant.setWidth(width);
            variant.setLength(length);
            variant.setCreatedAt(createdAt);
            variant.setUpdatedAt(updatedAt);
            return variant;
        }
    }

    public String getName() {
        return getTitle();
    }

    public void setName(String name) {
        this.title = name;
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

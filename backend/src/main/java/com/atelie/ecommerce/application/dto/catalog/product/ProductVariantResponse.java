package com.atelie.ecommerce.application.dto.catalog.product;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;

public class ProductVariantResponse {
    @JsonProperty("id")
    private UUID variantId;
    private UUID productId;

    @JsonProperty("sku")
    private String skuCode;

    @JsonProperty("gtin")
    private String gtin;

    private String slug;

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

    public ProductVariantResponse() {}

    public UUID getVariantId() { return variantId; }
    public void setVariantId(UUID variantId) { this.variantId = variantId; }
    public UUID getProductId() { return productId; }
    public void setProductId(UUID productId) { this.productId = productId; }
    public String getSkuCode() { return skuCode; }
    public void setSkuCode(String skuCode) { this.skuCode = skuCode; }
    public String getGtin() { return gtin; }
    public void setGtin(String gtin) { this.gtin = gtin; }
    public String getSlug() { return slug; }
    public void setSlug(String slug) { this.slug = slug; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public BigDecimal getOriginalPrice() { return originalPrice; }
    public void setOriginalPrice(BigDecimal originalPrice) { this.originalPrice = originalPrice; return; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Integer getStock() { return stock; }
    public void setStock(Integer stock) { this.stock = stock; }
    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }
    public String getSize() { return size; }
    public void setSize(String size) { this.size = size; }
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
    public List<String> getImages() { return images; }
    public void setImages(List<String> images) { this.images = images; }
    public List<ProductMediaResponse> getMedia() { return media; }
    public void setMedia(List<ProductMediaResponse> media) { this.media = media; }
    public BigDecimal getWeight() { return weight; }
    public void setWeight(BigDecimal weight) { this.weight = weight; }
    public BigDecimal getHeight() { return height; }
    public void setHeight(BigDecimal height) { this.height = height; }
    public BigDecimal getWidth() { return width; }
    public void setWidth(BigDecimal width) { this.width = width; }
    public BigDecimal getLength() { return length; }
    public void setLength(BigDecimal length) { this.length = length; }
    public Boolean getActive() { return active; }
    public void setActive(Boolean active) { this.active = active; }
    public Boolean getIsMain() { return isMain; }
    public void setIsMain(Boolean isMain) { this.isMain = isMain; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public static ProductVariantResponseBuilder builder() {
        return new ProductVariantResponseBuilder();
    }

    public static class ProductVariantResponseBuilder {
        private UUID variantId;
        private UUID productId;
        private String skuCode;
        private String gtin;
        private String slug;
        private BigDecimal price;
        private BigDecimal originalPrice;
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

        public ProductVariantResponseBuilder variantId(UUID variantId) { this.variantId = variantId; return this; }
        public ProductVariantResponseBuilder id(UUID variantId) { this.variantId = variantId; return this; }
        public ProductVariantResponseBuilder productId(UUID productId) { this.productId = productId; return this; }
        public ProductVariantResponseBuilder sku(String sku) { this.skuCode = sku; return this; }
        public ProductVariantResponseBuilder skuCode(String skuCode) { this.skuCode = skuCode; return this; }
        public ProductVariantResponseBuilder gtin(String gtin) { this.gtin = gtin; return this; }
        public ProductVariantResponseBuilder slug(String slug) { this.slug = slug; return this; }
        public ProductVariantResponseBuilder price(BigDecimal price) { this.price = price; return this; }
        public ProductVariantResponseBuilder originalPrice(BigDecimal originalPrice) { this.originalPrice = originalPrice; return this; }
        public ProductVariantResponseBuilder title(String title) { this.title = title; return this; }
        public ProductVariantResponseBuilder description(String description) { this.description = description; return this; }
        public ProductVariantResponseBuilder stock(Integer stock) { this.stock = stock; return this; }
        public ProductVariantResponseBuilder color(String color) { this.color = color; return this; }
        public ProductVariantResponseBuilder size(String size) { this.size = size; return this; }
        public ProductVariantResponseBuilder imageUrl(String imageUrl) { this.imageUrl = imageUrl; return this; }
        public ProductVariantResponseBuilder images(List<String> images) { this.images = images; return this; }
        public ProductVariantResponseBuilder media(List<ProductMediaResponse> media) { this.media = media; return this; }
        public ProductVariantResponseBuilder weight(BigDecimal weight) { this.weight = weight; return this; }
        public ProductVariantResponseBuilder height(BigDecimal height) { this.height = height; return this; }
        public ProductVariantResponseBuilder width(BigDecimal width) { this.width = width; return this; }
        public ProductVariantResponseBuilder length(BigDecimal length) { this.length = length; return this; }
        public ProductVariantResponseBuilder active(Boolean active) { this.active = active; return this; }
        public ProductVariantResponseBuilder isMain(Boolean isMain) { this.isMain = isMain; return this; }
        public ProductVariantResponseBuilder createdAt(LocalDateTime createdAt) { this.createdAt = createdAt; return this; }
        public ProductVariantResponseBuilder updatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; return this; }

        public ProductVariantResponse build() {
            ProductVariantResponse response = new ProductVariantResponse();
            response.setVariantId(variantId);
            response.setProductId(productId);
            response.setSkuCode(skuCode);
            response.setGtin(gtin);
            response.setSlug(slug);
            response.setPrice(price);
            response.setOriginalPrice(originalPrice);
            response.setTitle(title);
            response.setDescription(description);
            response.setStock(stock);
            response.setColor(color);
            response.setSize(size);
            response.setImageUrl(imageUrl);
            response.setImages(images);
            response.setMedia(media);
            response.setWeight(weight);
            response.setHeight(height);
            response.setWidth(width);
            response.setLength(length);
            response.setActive(active);
            response.setIsMain(isMain);
            response.setCreatedAt(createdAt);
            response.setUpdatedAt(updatedAt);
            return response;
        }
    }
}
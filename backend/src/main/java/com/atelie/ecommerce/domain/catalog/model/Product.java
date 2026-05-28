package com.atelie.ecommerce.domain.catalog.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public class Product {
    private UUID id;
    private String title;
    private UUID categoryId;
    private Boolean active;
    private Boolean alertEnabled;
    private List<ProductMedia> media;
    private List<ProductVariant> variants;
    private UUID parentVariantId;
    private Integer stock;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Product() {}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getCategoryId() { return categoryId; }
    public void setCategoryId(UUID categoryId) { this.categoryId = categoryId; }
    public Boolean getActive() { return active; }
    public void setActive(Boolean active) { this.active = active; }
    public Boolean getAlertEnabled() { return alertEnabled; }
    public void setAlertEnabled(Boolean alertEnabled) { this.alertEnabled = alertEnabled; }
    public List<ProductMedia> getMedia() { return media; }
    public void setMedia(List<ProductMedia> media) { this.media = media; }
    public List<ProductVariant> getVariants() { return variants; }
    public void setVariants(List<ProductVariant> variants) { this.variants = variants; }
    public UUID getParentVariantId() { return parentVariantId; }
    public void setParentVariantId(UUID parentVariantId) { this.parentVariantId = parentVariantId; }
    public Integer getStock() { return stock; }
    public void setStock(Integer stock) { this.stock = stock; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public void setTitle(String title) { this.title = title; }

    public void setDescription(String description) {
        ProductVariant main = ensureMainVariant();
        main.setDescription(description);
    }

    public void setPrice(java.math.BigDecimal price) {
        ProductVariant main = ensureMainVariant();
        main.setPrice(price);
    }

    public String getTitle() {
        if (this.title != null) return this.title;
        ProductVariant main = getMainVariant();
        return main != null ? main.getTitle() : null;
    }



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
				.filter(mediaItem -> mediaItem != null && mediaItem.getUrl() != null && Boolean.TRUE.equals(mediaItem.isMain()))
				.map(ProductMedia::getUrl)
				.findFirst()
				.orElseGet(() -> media.stream()
						.filter(mediaItem -> mediaItem != null && mediaItem.getUrl() != null)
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

    public ProductVariant ensureMainVariant() {
        ProductVariant main = getMainVariant();
        if (main == null) {
            main = ProductVariant.builder().isMain(true).active(true).build();
            if (this.variants == null) this.variants = new java.util.ArrayList<>();
            this.variants.add(main);
        }
        return main;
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

    public BigDecimal getWeight() { ProductVariant main = getMainVariant(); return main != null ? main.getWeight() : null; }
    public BigDecimal getHeight() { ProductVariant main = getMainVariant(); return main != null ? main.getHeight() : null; }
    public BigDecimal getWidth()  { ProductVariant main = getMainVariant(); return main != null ? main.getWidth() : null; }
    public BigDecimal getLength() { ProductVariant main = getMainVariant(); return main != null ? main.getLength() : null; }

    public static ProductBuilder builder() { return new ProductBuilder(); }

    public static class ProductBuilder {
        private UUID id;
        private String title;
        private UUID categoryId;
        private Boolean active;
        private Boolean alertEnabled;
        private List<ProductMedia> media;
        private List<ProductVariant> variants;
        private UUID parentVariantId;
        private Integer stock;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
        private BigDecimal price;
        private String description;
        private BigDecimal weight;
        private BigDecimal height;

        public ProductBuilder id(UUID id) { this.id = id; return this; }
        public ProductBuilder title(String title) { this.title = title; return this; }
        public ProductBuilder categoryId(UUID categoryId) { this.categoryId = categoryId; return this; }
        public ProductBuilder active(Boolean active) { this.active = active; return this; }
        public ProductBuilder alertEnabled(Boolean alertEnabled) { this.alertEnabled = alertEnabled; return this; }
        public ProductBuilder media(List<ProductMedia> media) { this.media = media; return this; }
        public ProductBuilder variants(List<ProductVariant> variants) { this.variants = variants; return this; }
        public ProductBuilder parentVariantId(UUID parentVariantId) { this.parentVariantId = parentVariantId; return this; }
        public ProductBuilder stock(Integer stock) { this.stock = stock; return this; }
        public ProductBuilder createdAt(LocalDateTime createdAt) { this.createdAt = createdAt; return this; }
        public ProductBuilder updatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; return this; }
        public ProductBuilder price(BigDecimal price) { this.price = price; return this; }
        public ProductBuilder imageUrl(String imageUrl) {
            if (this.media == null) { this.media = new java.util.ArrayList<>(); }
            this.media.add(ProductMedia.builder().url(imageUrl).type("IMAGE").isMain(true).build());
            return this;
        }
        public ProductBuilder description(String description) { this.description = description; return this; }
        public ProductBuilder weight(BigDecimal weight) { this.weight = weight; return this; }
        public ProductBuilder height(BigDecimal height) { this.height = height; return this; }

        public Product build() {
            Product product = new Product();
            product.setId(id);
            product.setTitle(title);
            product.setCategoryId(categoryId);
            product.setActive(active);
            product.setAlertEnabled(alertEnabled);
            product.setMedia(media);
            product.setVariants(variants);
            product.setParentVariantId(parentVariantId);
            product.setStock(stock);
            product.setCreatedAt(createdAt);
            product.setUpdatedAt(updatedAt);

            if (product.getVariants() == null || product.getVariants().isEmpty()) {
                if (this.price != null || this.description != null || this.weight != null || this.height != null) {
                    ProductVariant defaultVariant = ProductVariant.builder()
                        .title(this.title)
                        .price(this.price)
                        .description(this.description)
                        .weight(this.weight)
                        .height(this.height)
                        .isMain(true)
                        .active(true)
                        .build();
                    product.setVariants(new java.util.ArrayList<>(java.util.List.of(defaultVariant)));
                }
            } else {
                ProductVariant main = product.getMainVariant();
                if (main != null) {
                    if (this.price != null) main.setPrice(this.price);
                    if (this.description != null) main.setDescription(this.description);
                    if (this.weight != null) main.setWeight(this.weight);
                    if (this.height != null) main.setHeight(this.height);
                }
            }
            return product;
        }
    }
}
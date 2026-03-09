package com.atelie.ecommerce.api.catalog.product.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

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

    private List<MediaItem> media;
    private List<VariantRequest> variants;
    private List<UUID> marketplaceIds;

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

    public List<MediaItem> getMedia() { return media; }
    public void setMedia(List<MediaItem> media) { this.media = media; }

    public List<VariantRequest> getVariants() { return variants; }
    public void setVariants(List<VariantRequest> variants) { this.variants = variants; }

    public List<UUID> getMarketplaceIds() { return marketplaceIds; }
    public void setMarketplaceIds(List<UUID> marketplaceIds) { this.marketplaceIds = marketplaceIds; }

    public static record MediaItem(String url, String type, Boolean isMain) {}

    public static record VariantRequest(
        UUID id,
        String sku,
        BigDecimal price,
        BigDecimal originalPrice,
        Integer stock,
        Map<String, String> attributes,
        String imageUrl,
        List<MediaItem> media
    ) {}
}

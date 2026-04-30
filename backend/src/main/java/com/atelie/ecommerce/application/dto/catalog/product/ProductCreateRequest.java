package com.atelie.ecommerce.application.dto.catalog.product;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import com.fasterxml.jackson.annotation.JsonProperty;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductCreateRequest {

@NotBlank(message = "O título do produto é obrigatório.")
@Size(max = 255, message = "O título não pode exceder 255 caracteres.")
private String title;

public String getName() { return title; }
public void setName(String name) { this.title = name; }

public static ProductCreateRequestBuilder builder() {
return new ProductCreateRequestBuilder();
}

public static class ProductCreateRequestBuilder {
private String title;
private String description;
private BigDecimal price;
private BigDecimal originalPrice;
private UUID categoryId;
private BigDecimal weight;
private BigDecimal height;
private BigDecimal width;
private BigDecimal length;
private Boolean active;
private List<VariantRequest> variants;
private UUID parentVariantId;
private Boolean alertEnabled;

public ProductCreateRequestBuilder title(String title) { this.title = title; return this; }
public ProductCreateRequestBuilder name(String name) { this.title = name; return this; }
public ProductCreateRequestBuilder description(String description) { this.description = description; return this; }
public ProductCreateRequestBuilder price(BigDecimal price) { this.price = price; return this; }
public ProductCreateRequestBuilder originalPrice(BigDecimal originalPrice) { this.originalPrice = originalPrice; return this; }
public ProductCreateRequestBuilder categoryId(UUID categoryId) { this.categoryId = categoryId; return this; }
public ProductCreateRequestBuilder weight(BigDecimal weight) { this.weight = weight; return this; }
public ProductCreateRequestBuilder height(BigDecimal height) { this.height = height; return this; }
public ProductCreateRequestBuilder width(BigDecimal width) { this.width = width; return this; }
public ProductCreateRequestBuilder length(BigDecimal length) { this.length = length; return this; }
public ProductCreateRequestBuilder active(Boolean active) { this.active = active; return this; }
public ProductCreateRequestBuilder variants(List<VariantRequest> variants) { this.variants = variants; return this; }
public ProductCreateRequestBuilder parentVariantId(UUID parentVariantId) { this.parentVariantId = parentVariantId; return this; }
public ProductCreateRequestBuilder alertEnabled(Boolean alertEnabled) { this.alertEnabled = alertEnabled; return this; }

public ProductCreateRequest build() {
ProductCreateRequest request = new ProductCreateRequest();
request.setTitle(title);
request.setDescription(description);
request.setPrice(price);
request.setOriginalPrice(originalPrice);
request.setCategoryId(categoryId);
request.setWeight(weight);
request.setHeight(height);
request.setWidth(width);
request.setLength(length);
request.setActive(active);
request.setVariants(variants);
request.setParentVariantId(parentVariantId);
request.setAlertEnabled(alertEnabled);
return request;
}
}

    private String description;

    @NotNull(message = "O preço é obrigatório.")
    @PositiveOrZero(message = "O preço não pode ser negativo.")
    private BigDecimal price;

    @PositiveOrZero(message = "O preço original não pode ser negativo.")
    private BigDecimal originalPrice;

    @NotNull(message = "A categoria é obrigatória.")
    @JsonProperty("category")
    private UUID categoryId;

    @NotNull(message = "O peso é obrigatório.")
    @PositiveOrZero(message = "O peso não pode ser negativo.")
    private BigDecimal weight;

    @NotNull(message = "A altura é obrigatória.")
    @PositiveOrZero(message = "A altura não pode ser negativo.")
    private BigDecimal height;

    @NotNull(message = "A largura é obrigatória.")
    @PositiveOrZero(message = "A largura não pode ser negativa.")
    private BigDecimal width;

    @NotNull(message = "O comprimento é obrigatório.")
    @PositiveOrZero(message = "O comprimento não pode ser negativo.")
    private BigDecimal length;

    @NotNull(message = "O campo ativo é obrigatório.")
    private Boolean active;

    @Valid
    private List<VariantRequest> variants;

    private UUID parentVariantId;
    private Boolean alertEnabled;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MediaItem {
        @JsonProperty("url")
        private String url;

        private String type;
        private Boolean isMain;

        public String getUrl() {
            return url;
        }

        public String getType() {
            return type;
        }

        public Boolean getIsMain() {
            return isMain != null && isMain;
        }
    }

@Data
@NoArgsConstructor
@AllArgsConstructor
public static class VariantRequest {
@JsonProperty("sku")
private String sku;

@NotBlank(message = "O título da variante é obrigatório.")
@Size(max = 255, message = "O título da variante não pode exceder 255 caracteres.")
private String title;

public String getName() { return title; }
public void setName(String name) { this.title = name; }

public static VariantRequestBuilder builder() {
return new VariantRequestBuilder();
}

public static class VariantRequestBuilder {
private String sku;
private String title;
private String description;
private BigDecimal price;
private BigDecimal originalPrice;
private Integer stock;
private BigDecimal weight;
private BigDecimal height;
private BigDecimal width;
private BigDecimal length;
private String color;
private String size;
private String imageUrl;
private List<MediaItem> media;
private Boolean isMain;

public VariantRequestBuilder sku(String sku) { this.sku = sku; return this; }
public VariantRequestBuilder title(String title) { this.title = title; return this; }
public VariantRequestBuilder name(String name) { this.title = name; return this; }
public VariantRequestBuilder description(String description) { this.description = description; return this; }
public VariantRequestBuilder price(BigDecimal price) { this.price = price; return this; }
public VariantRequestBuilder originalPrice(BigDecimal originalPrice) { this.originalPrice = originalPrice; return this; }
public VariantRequestBuilder stock(Integer stock) { this.stock = stock; return this; }
public VariantRequestBuilder weight(BigDecimal weight) { this.weight = weight; return this; }
public VariantRequestBuilder height(BigDecimal height) { this.height = height; return this; }
public VariantRequestBuilder width(BigDecimal width) { this.width = width; return this; }
public VariantRequestBuilder length(BigDecimal length) { this.length = length; return this; }
public VariantRequestBuilder color(String color) { this.color = color; return this; }
public VariantRequestBuilder size(String size) { this.size = size; return this; }
public VariantRequestBuilder imageUrl(String imageUrl) { this.imageUrl = imageUrl; return this; }
public VariantRequestBuilder media(List<MediaItem> media) { this.media = media; return this; }
public VariantRequestBuilder isMain(Boolean isMain) { this.isMain = isMain; return this; }

public VariantRequest build() {
VariantRequest request = new VariantRequest();
request.setSku(sku);
request.setTitle(title);
request.setDescription(description);
request.setPrice(price);
request.setOriginalPrice(originalPrice);
request.setStock(stock);
request.setWeight(weight);
request.setHeight(height);
request.setWidth(width);
request.setLength(length);
request.setColor(color);
request.setSize(size);
request.setImageUrl(imageUrl);
request.setMedia(media);
request.setIsMain(isMain);
return request;
}
}

        private String description;

        @NotNull(message = "O preço da variante é obrigatório.")
        @PositiveOrZero(message = "O preço da variante não pode ser negativo.")
        private BigDecimal price;

        @PositiveOrZero(message = "O preço original da variante não pode ser negativo.")
        private BigDecimal originalPrice;

        @NotNull(message = "O estoque da variante é obrigatório.")
        @PositiveOrZero(message = "O estoque não pode ser negativo.")
        private Integer stock;

        @NotNull(message = "O peso da variante é obrigatório.")
        @PositiveOrZero(message = "O peso da variante não pode ser negativo.")
        private BigDecimal weight;

        @NotNull(message = "A altura da variante é obrigatória.")
        @PositiveOrZero(message = "A altura da variante não pode ser negativa.")
        private BigDecimal height;

        @NotNull(message = "A largura da variante é obrigatória.")
        @PositiveOrZero(message = "A largura da variante não pode ser negativa.")
        private BigDecimal width;

        @NotNull(message = "O comprimento da variante é obrigatório.")
        @PositiveOrZero(message = "O comprimento da variante não pode ser negativo.")
        private BigDecimal length;

        private String color;
        private String size;
        private String imageUrl;
        private List<MediaItem> media;
        private Boolean isMain;

        public UUID getId() {
            return null;
        }
    }
}
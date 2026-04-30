package com.atelie.ecommerce.application.dto.catalog.product;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import lombok.Getter;
import lombok.Setter;

import org.springframework.hateoas.RepresentationModel;
import org.springframework.hateoas.server.core.Relation;

import com.fasterxml.jackson.annotation.JsonProperty;

@Getter
@Setter
@Relation(collectionRelation = "items")
public class ProductResponse extends RepresentationModel<ProductResponse> {
private UUID productId;

public UUID getId() {
return productId;
}

public String getName() { return title; }
public void setName(String name) { this.title = name; }

@JsonProperty("title")
private String title;

  	private String description;

 	private BigDecimal price;
 	private BigDecimal originalPrice;
 	private BigDecimal lastNotifiedPrice;

 	private Integer stock;

 	private BigDecimal weight;
 	private BigDecimal height;
 	private BigDecimal width;
 	private BigDecimal length;
 	private String imageUrl;

 	@JsonProperty("discountPercentage")
 	private Integer discountPercentage;

 	@JsonProperty("category")
 	private UUID categoryId;

 	private List<String> images;
 	private List<ProductMediaResponse> media;
 	private List<ProductVariantResponse> variants;
 	private Boolean active;
 	private Boolean alertEnabled;
 	private LocalDateTime createdAt;
 	private LocalDateTime updatedAt;
private UUID parentVariantId;

public static ProductResponseBuilder builder() {
return new ProductResponseBuilder();
}

public static class ProductResponseBuilder {
private UUID productId;
private String title;
private String description;
private BigDecimal price;
private BigDecimal originalPrice;
private BigDecimal lastNotifiedPrice;
private Integer stock;
private BigDecimal weight;
private BigDecimal height;
private BigDecimal width;
private BigDecimal length;
private String imageUrl;
private Integer discountPercentage;
private UUID categoryId;
private List<String> images;
private List<ProductMediaResponse> media;
private List<ProductVariantResponse> variants;
private Boolean active;
private Boolean alertEnabled;
private LocalDateTime createdAt;
private LocalDateTime updatedAt;
private UUID parentVariantId;

public ProductResponseBuilder productId(UUID productId) { this.productId = productId; return this; }
public ProductResponseBuilder title(String title) { this.title = title; return this; }
public ProductResponseBuilder name(String name) { this.title = name; return this; }
public ProductResponseBuilder description(String description) { this.description = description; return this; }
public ProductResponseBuilder price(BigDecimal price) { this.price = price; return this; }
public ProductResponseBuilder originalPrice(BigDecimal originalPrice) { this.originalPrice = originalPrice; return this; }
public ProductResponseBuilder lastNotifiedPrice(BigDecimal lastNotifiedPrice) { this.lastNotifiedPrice = lastNotifiedPrice; return this; }
public ProductResponseBuilder stock(Integer stock) { this.stock = stock; return this; }
public ProductResponseBuilder weight(BigDecimal weight) { this.weight = weight; return this; }
public ProductResponseBuilder height(BigDecimal height) { this.height = height; return this; }
public ProductResponseBuilder width(BigDecimal width) { this.width = width; return this; }
public ProductResponseBuilder length(BigDecimal length) { this.length = length; return this; }
public ProductResponseBuilder imageUrl(String imageUrl) { this.imageUrl = imageUrl; return this; }
public ProductResponseBuilder discountPercentage(Integer discountPercentage) { this.discountPercentage = discountPercentage; return this; }
public ProductResponseBuilder categoryId(UUID categoryId) { this.categoryId = categoryId; return this; }
public ProductResponseBuilder images(List<String> images) { this.images = images; return this; }
public ProductResponseBuilder media(List<ProductMediaResponse> media) { this.media = media; return this; }
public ProductResponseBuilder variants(List<ProductVariantResponse> variants) { this.variants = variants; return this; }
public ProductResponseBuilder active(Boolean active) { this.active = active; return this; }
public ProductResponseBuilder alertEnabled(Boolean alertEnabled) { this.alertEnabled = alertEnabled; return this; }
public ProductResponseBuilder createdAt(LocalDateTime createdAt) { this.createdAt = createdAt; return this; }
public ProductResponseBuilder updatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; return this; }
public ProductResponseBuilder parentVariantId(UUID parentVariantId) { this.parentVariantId = parentVariantId; return this; }

public ProductResponse build() {
ProductResponse response = new ProductResponse();
response.setProductId(productId);
response.setTitle(title);
response.setDescription(description);
response.setPrice(price);
response.setOriginalPrice(originalPrice);
response.setLastNotifiedPrice(lastNotifiedPrice);
response.setStock(stock);
response.setWeight(weight);
response.setHeight(height);
response.setWidth(width);
response.setLength(length);
response.setImageUrl(imageUrl);
response.setDiscountPercentage(discountPercentage);
response.setCategoryId(categoryId);
response.setImages(images);
response.setMedia(media);
response.setVariants(variants);
response.setActive(active);
response.setAlertEnabled(alertEnabled);
response.setCreatedAt(createdAt);
response.setUpdatedAt(updatedAt);
response.setParentVariantId(parentVariantId);
return response;
}
}
}

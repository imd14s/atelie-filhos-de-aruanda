package com.atelie.ecommerce.application.dto.catalog.product;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import org.springframework.hateoas.RepresentationModel;
import org.springframework.hateoas.server.core.Relation;

import com.fasterxml.jackson.annotation.JsonProperty;

@Getter
@Setter
@Builder
@Relation(collectionRelation = "items")
public class ProductResponse extends RepresentationModel<ProductResponse> {
 	private UUID productId;

 	public UUID getId() {
 		return productId;
 	}

 	@JsonProperty("title")
 	private String name;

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
 	@SuppressWarnings("PMD.UnusedPrivateField")
 	private UUID id;

 		public ProductResponseBuilder id(UUID id) {
 			this.id = id;
 			return this;
 		}

 		public ProductResponseBuilder productId(UUID productId) {
 			this.id = productId;
 			return this;
 		}
 	}
 }

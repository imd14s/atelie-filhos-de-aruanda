package com.atelie.ecommerce.domain.marketing.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public class ProductFavorite {
	private UUID userId;
	private UUID productId;
	private UUID variantId;
	private String productName;
	private String productImage;
	private BigDecimal productPrice;
	private LocalDateTime createdAt;

	public ProductFavorite() {
	}

	public ProductFavorite(UUID userId, UUID productId, UUID variantId, String productName, String productImage,
			BigDecimal productPrice, LocalDateTime createdAt) {
		this.userId = userId;
		this.productId = productId;
		this.variantId = variantId;
		this.productName = productName;
		this.productImage = productImage;
		this.productPrice = productPrice;
		this.createdAt = createdAt;
	}

	public UUID getUserId() {
		return userId;
	}

	public void setUserId(UUID userId) {
		this.userId = userId;
	}

	public UUID getProductId() {
		return productId;
	}

	public void setProductId(UUID productId) {
		this.productId = productId;
	}

	public UUID getVariantId() {
		return variantId;
	}

	public void setVariantId(UUID variantId) {
		this.variantId = variantId;
	}

	public String getProductName() {
		return productName;
	}

	public void setProductName(String productName) {
		this.productName = productName;
	}

	public String getProductImage() {
		return productImage;
	}

	public void setProductImage(String productImage) {
		this.productImage = productImage;
	}

	public BigDecimal getProductPrice() {
		return productPrice;
	}

	public void setProductPrice(BigDecimal productPrice) {
		this.productPrice = productPrice;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(LocalDateTime createdAt) {
		this.createdAt = createdAt;
	}

	public static ProductFavoriteBuilder builder() {
		return new ProductFavoriteBuilder();
	}

	public static class ProductFavoriteBuilder {
		private UUID userId;
		private UUID productId;
		private UUID variantId;
		private String productName;
		private String productImage;
		private BigDecimal productPrice;
		private LocalDateTime createdAt;

		public ProductFavoriteBuilder userId(UUID userId) {
			this.userId = userId;
			return this;
		}

		public ProductFavoriteBuilder productId(UUID productId) {
			this.productId = productId;
			return this;
		}

		public ProductFavoriteBuilder variantId(UUID variantId) {
			this.variantId = variantId;
			return this;
		}

		public ProductFavoriteBuilder productName(String productName) {
			this.productName = productName;
			return this;
		}

		public ProductFavoriteBuilder productImage(String productImage) {
			this.productImage = productImage;
			return this;
		}

		public ProductFavoriteBuilder productPrice(BigDecimal productPrice) {
			this.productPrice = productPrice;
			return this;
		}

		public ProductFavoriteBuilder createdAt(LocalDateTime createdAt) {
			this.createdAt = createdAt;
			return this;
		}

		public ProductFavorite build() {
			return new ProductFavorite(userId, productId, variantId, productName, productImage, productPrice, createdAt);
		}
	}
}

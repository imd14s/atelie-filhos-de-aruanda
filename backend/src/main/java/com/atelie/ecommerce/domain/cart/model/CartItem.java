package com.atelie.ecommerce.domain.cart.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public class CartItem {
	private UUID id;
	private UUID cartId;
	private UUID productId;
	private UUID variantId;
	private String slug;
	private String productName;
	private BigDecimal price;
	private String imageUrl;
	private Integer quantity;
	private LocalDateTime addedAt;

	public CartItem() {
	}

	public CartItem(UUID id, UUID cartId, UUID productId, UUID variantId, String productName, BigDecimal price,
			String imageUrl, Integer quantity, LocalDateTime addedAt) {
		this.id = id;
		this.cartId = cartId;
		this.productId = productId;
		this.variantId = variantId;
		this.productName = productName;
		this.price = price;
		this.imageUrl = imageUrl;
		this.quantity = quantity;
		this.addedAt = addedAt;
	}

	public UUID getId() {
		return id;
	}

	public void setId(UUID id) {
		this.id = id;
	}

	public UUID getCartId() {
		return cartId;
	}

	public void setCartId(UUID cartId) {
		this.cartId = cartId;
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

	public String getSlug() {
		return slug;
	}

	public void setSlug(String slug) {
		this.slug = slug;
	}

	public String getProductName() {
		return productName;
	}

	public void setProductName(String productName) {
		this.productName = productName;
	}

	public BigDecimal getPrice() {
		return price;
	}

	public void setPrice(BigDecimal price) {
		this.price = price;
	}

	public String getImageUrl() {
		return imageUrl;
	}

	public void setImageUrl(String imageUrl) {
		this.imageUrl = imageUrl;
	}

	public Integer getQuantity() {
		return quantity;
	}

	public void setQuantity(Integer quantity) {
		this.quantity = quantity;
	}

	public LocalDateTime getAddedAt() {
		return addedAt;
	}

	public void setAddedAt(LocalDateTime addedAt) {
		this.addedAt = addedAt;
	}

	public static CartItemBuilder builder() {
		return new CartItemBuilder();
	}

	public static class CartItemBuilder {
		private UUID id;
		private UUID cartId;
		private UUID productId;
		private UUID variantId;
		private String slug;
		private String productName;
		private BigDecimal price;
		private String imageUrl;
		private Integer quantity;
		private LocalDateTime addedAt;

		public CartItemBuilder id(UUID id) {
			this.id = id;
			return this;
		}

		public CartItemBuilder cartId(UUID cartId) {
			this.cartId = cartId;
			return this;
		}

		public CartItemBuilder productId(UUID productId) {
			this.productId = productId;
			return this;
		}

		public CartItemBuilder variantId(UUID variantId) {
			this.variantId = variantId;
			return this;
		}

		public CartItemBuilder slug(String slug) {
			this.slug = slug;
			return this;
		}

		public CartItemBuilder productName(String productName) {
			this.productName = productName;
			return this;
		}

		public CartItemBuilder price(BigDecimal price) {
			this.price = price;
			return this;
		}

		public CartItemBuilder imageUrl(String imageUrl) {
			this.imageUrl = imageUrl;
			return this;
		}

		public CartItemBuilder quantity(Integer quantity) {
			this.quantity = quantity;
			return this;
		}

		public CartItemBuilder addedAt(LocalDateTime addedAt) {
			this.addedAt = addedAt;
			return this;
		}

		public CartItem build() {
			CartItem item = new CartItem(id, cartId, productId, variantId, productName, price, imageUrl, quantity, addedAt);
			item.setSlug(slug);
			return item;
		}
	}
}

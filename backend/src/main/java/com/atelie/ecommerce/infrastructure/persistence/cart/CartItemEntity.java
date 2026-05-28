package com.atelie.ecommerce.infrastructure.persistence.cart;

import java.time.LocalDateTime;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;

@Entity
@Table(name = "cart_items")
public class CartItemEntity {

	@Id
	@Column(name = "id")
	private UUID id;

	@ManyToOne
	@JoinColumn(name = "cart_id")
	private CartEntity cart;

	@ManyToOne
	@JoinColumn(name = "product_id")
	@org.hibernate.annotations.BatchSize(size = 50)
	private ProductEntity product;

	@ManyToOne
	@JoinColumn(name = "variant_id")
	@org.hibernate.annotations.BatchSize(size = 50)
	private ProductVariantEntity variant;

	@Column(nullable = false)
	private Integer quantity;

	@Column(name = "added_at")
	private LocalDateTime addedAt;

	public CartItemEntity() {
	}

	public CartItemEntity(UUID id, CartEntity cart, ProductEntity product, ProductVariantEntity variant,
			Integer quantity, LocalDateTime addedAt) {
		this.id = id;
		this.cart = cart;
		this.product = product;
		this.variant = variant;
		this.quantity = quantity;
		this.addedAt = addedAt;
	}

	public UUID getId() {
		return id;
	}

	public void setId(UUID id) {
		this.id = id;
	}

	public CartEntity getCart() {
		return cart;
	}

	public void setCart(CartEntity cart) {
		this.cart = cart;
	}

	public ProductEntity getProduct() {
		return product;
	}

	public void setProduct(ProductEntity product) {
		this.product = product;
	}

	public ProductVariantEntity getVariant() {
		return variant;
	}

	public void setVariant(ProductVariantEntity variant) {
		this.variant = variant;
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

	@PrePersist
	protected void onAdded() {
		if (id == null) {
			id = UUID.randomUUID();
		}
		addedAt = LocalDateTime.now();
	}

	public static CartItemEntityBuilder builder() {
		return new CartItemEntityBuilder();
	}

	public static class CartItemEntityBuilder {
		private UUID id;
		private CartEntity cart;
		private ProductEntity product;
		private ProductVariantEntity variant;
		private Integer quantity;
		private LocalDateTime addedAt;

		public CartItemEntityBuilder id(UUID id) {
			this.id = id;
			return this;
		}

		public CartItemEntityBuilder cart(CartEntity cart) {
			this.cart = cart;
			return this;
		}

		public CartItemEntityBuilder product(ProductEntity product) {
			this.product = product;
			return this;
		}

		public CartItemEntityBuilder variant(ProductVariantEntity variant) {
			this.variant = variant;
			return this;
		}

		public CartItemEntityBuilder quantity(Integer quantity) {
			this.quantity = quantity;
			return this;
		}

		public CartItemEntityBuilder addedAt(LocalDateTime addedAt) {
			this.addedAt = addedAt;
			return this;
		}

		public CartItemEntity build() {
			return new CartItemEntity(id, cart, product, variant, quantity, addedAt);
		}
	}
}

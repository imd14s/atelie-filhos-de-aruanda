package com.atelie.ecommerce.domain.cart.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class Cart {
	private UUID cartId;
	private UUID userId;
	private List<CartItem> items = new ArrayList<>();
	private LocalDateTime createdAt;
	private LocalDateTime updatedAt;

	public Cart() {
	}

	public Cart(UUID cartId, UUID userId, List<CartItem> items, LocalDateTime createdAt, LocalDateTime updatedAt) {
		this.cartId = cartId;
		this.userId = userId;
		this.items = items != null ? items : new ArrayList<>();
		this.createdAt = createdAt;
		this.updatedAt = updatedAt;
	}

	public UUID getCartId() {
		return cartId;
	}

	public void setCartId(UUID cartId) {
		this.cartId = cartId;
	}

	public UUID getUserId() {
		return userId;
	}

	public void setUserId(UUID userId) {
		this.userId = userId;
	}

	public List<CartItem> getItems() {
		return items;
	}

	public void setItems(List<CartItem> items) {
		this.items = items;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(LocalDateTime createdAt) {
		this.createdAt = createdAt;
	}

	public LocalDateTime getUpdatedAt() {
		return updatedAt;
	}

	public void setUpdatedAt(LocalDateTime updatedAt) {
		this.updatedAt = updatedAt;
	}

	public static CartBuilder builder() {
		return new CartBuilder();
	}

	public static class CartBuilder {
		private UUID cartId;
		private UUID userId;
		private List<CartItem> items = new ArrayList<>();
		private LocalDateTime createdAt;
		private LocalDateTime updatedAt;

		public CartBuilder cartId(UUID cartId) {
			this.cartId = cartId;
			return this;
		}

		public CartBuilder userId(UUID userId) {
			this.userId = userId;
			return this;
		}

		public CartBuilder items(List<CartItem> items) {
			this.items = items;
			return this;
		}

		public CartBuilder createdAt(LocalDateTime createdAt) {
			this.createdAt = createdAt;
			return this;
		}

		public CartBuilder updatedAt(LocalDateTime updatedAt) {
			this.updatedAt = updatedAt;
			return this;
		}

		public Cart build() {
			return new Cart(cartId, userId, items, createdAt, updatedAt);
		}
	}
}

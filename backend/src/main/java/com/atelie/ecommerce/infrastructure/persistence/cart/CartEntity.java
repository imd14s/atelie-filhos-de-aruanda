package com.atelie.ecommerce.infrastructure.persistence.cart;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;

@Entity
@Table(name = "carts")
public class CartEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	@Column(name = "id")
	private UUID cartId;

	@OneToOne
	@JoinColumn(name = "user_id", referencedColumnName = "id")
	private UserEntity user;

	@OneToMany(mappedBy = "cart", cascade = CascadeType.ALL, orphanRemoval = true)
	@org.hibernate.annotations.BatchSize(size = 20)
	private List<CartItemEntity> items = new ArrayList<>();

	@Column(name = "created_at")
	private LocalDateTime createdAt;

	@Column(name = "updated_at")
	private LocalDateTime updatedAt;

	public CartEntity() {
	}

	public CartEntity(UUID cartId, UserEntity user, List<CartItemEntity> items, LocalDateTime createdAt,
			LocalDateTime updatedAt) {
		this.cartId = cartId;
		this.user = user;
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

	public UserEntity getUser() {
		return user;
	}

	public void setUser(UserEntity user) {
		this.user = user;
	}

	public List<CartItemEntity> getItems() {
		return items;
	}

	public void setItems(List<CartItemEntity> items) {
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

	@PrePersist
	protected void onCreate() {
		createdAt = LocalDateTime.now();
		updatedAt = LocalDateTime.now();
	}

	@PreUpdate
	protected void onUpdate() {
		updatedAt = LocalDateTime.now();
	}

	// Compatibility getters/setters
	public UUID getId() {
		return cartId;
	}

	public void setId(UUID cartId) {
		this.cartId = cartId;
	}

	public static CartEntityBuilder builder() {
		return new CartEntityBuilder();
	}

	public static class CartEntityBuilder {
		private UUID cartId;
		private UserEntity user;
		private List<CartItemEntity> items = new ArrayList<>();
		private LocalDateTime createdAt;
		private LocalDateTime updatedAt;

		public CartEntityBuilder cartId(UUID cartId) {
			this.cartId = cartId;
			return this;
		}

		public CartEntityBuilder user(UserEntity user) {
			this.user = user;
			return this;
		}

		public CartEntityBuilder items(List<CartItemEntity> items) {
			this.items = items;
			return this;
		}

		public CartEntityBuilder createdAt(LocalDateTime createdAt) {
			this.createdAt = createdAt;
			return this;
		}

		public CartEntityBuilder updatedAt(LocalDateTime updatedAt) {
			this.updatedAt = updatedAt;
			return this;
		}

		public CartEntity build() {
			return new CartEntity(cartId, user, items, createdAt, updatedAt);
		}
	}
}

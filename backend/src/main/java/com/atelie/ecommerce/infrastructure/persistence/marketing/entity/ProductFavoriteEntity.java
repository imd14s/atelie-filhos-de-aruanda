package com.atelie.ecommerce.infrastructure.persistence.marketing.entity;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;

@Entity
@Table(name = "product_favorites")
public class ProductFavoriteEntity {

	@EmbeddedId
	private FavoriteId favoriteId;

	@ManyToOne(fetch = FetchType.LAZY)
	@MapsId("userId")
	@JoinColumn(name = "user_id")
	private UserEntity user;

	@ManyToOne(fetch = FetchType.LAZY)
	@MapsId("productId")
	@JoinColumn(name = "product_id")
	private ProductEntity product;

	@Column(name = "created_at")
	private LocalDateTime createdAt;

	public ProductFavoriteEntity() {
	}

	public ProductFavoriteEntity(FavoriteId favoriteId, UserEntity user, ProductEntity product,
			LocalDateTime createdAt) {
		this.favoriteId = favoriteId;
		this.user = user;
		this.product = product;
		this.createdAt = createdAt;
	}

	@PrePersist
	protected void onCreate() {
		if (createdAt == null)
			createdAt = LocalDateTime.now();
	}

	public FavoriteId getFavoriteId() {
		return favoriteId;
	}

	public void setFavoriteId(FavoriteId favoriteId) {
		this.favoriteId = favoriteId;
	}

	public UserEntity getUser() {
		return user;
	}

	public void setUser(UserEntity user) {
		this.user = user;
	}

	public ProductEntity getProduct() {
		return product;
	}

	public void setProduct(ProductEntity product) {
		this.product = product;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(LocalDateTime createdAt) {
		this.createdAt = createdAt;
	}

	public static ProductFavoriteEntityBuilder builder() {
		return new ProductFavoriteEntityBuilder();
	}

	public static class ProductFavoriteEntityBuilder {
		private FavoriteId favoriteId;
		private UserEntity user;
		private ProductEntity product;
		private LocalDateTime createdAt;

		public ProductFavoriteEntityBuilder favoriteId(FavoriteId favoriteId) {
			this.favoriteId = favoriteId;
			return this;
		}

		public ProductFavoriteEntityBuilder user(UserEntity user) {
			this.user = user;
			return this;
		}

		public ProductFavoriteEntityBuilder product(ProductEntity product) {
			this.product = product;
			return this;
		}

		public ProductFavoriteEntityBuilder createdAt(LocalDateTime createdAt) {
			this.createdAt = createdAt;
			return this;
		}

		public ProductFavoriteEntity build() {
			return new ProductFavoriteEntity(favoriteId, user, product, createdAt);
		}
	}

	@Embeddable
	public static class FavoriteId implements Serializable {
		private UUID userId;
		private UUID productId;
		private UUID variantId;

		public FavoriteId() {
		}

		public FavoriteId(UUID userId, UUID productId, UUID variantId) {
			this.userId = userId;
			this.productId = productId;
			this.variantId = variantId;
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

		@Override
		public boolean equals(Object other) {
			if (this == other)
				return true;
			if (other == null || getClass() != other.getClass())
				return false;
			FavoriteId that = (FavoriteId) other;
			if (userId != null ? !userId.equals(that.userId) : that.userId != null)
				return false;
			if (productId != null ? !productId.equals(that.productId) : that.productId != null)
				return false;
			return variantId != null ? variantId.equals(that.variantId) : that.variantId == null;
		}

		@Override
		public int hashCode() {
			int result = userId != null ? userId.hashCode() : 0;
			result = 31 * result + (productId != null ? productId.hashCode() : 0);
			result = 31 * result + (variantId != null ? variantId.hashCode() : 0);
			return result;
		}
	}
}

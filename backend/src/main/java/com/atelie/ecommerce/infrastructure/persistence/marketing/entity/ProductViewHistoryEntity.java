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
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;

@Entity
@Table(name = "product_view_history")
public class ProductViewHistoryEntity {

	@EmbeddedId
	private HistoryId id;

	@ManyToOne(fetch = FetchType.LAZY)
	@MapsId("userId")
	@JoinColumn(name = "user_id")
	private UserEntity user;

	@ManyToOne(fetch = FetchType.LAZY)
	@MapsId("productId")
	@JoinColumn(name = "product_id")
	private ProductEntity product;

	@Column(name = "viewed_at")
	private LocalDateTime viewedAt;

	public ProductViewHistoryEntity() {
	}

	public ProductViewHistoryEntity(HistoryId id, UserEntity user, ProductEntity product, LocalDateTime viewedAt) {
		this.id = id;
		this.user = user;
		this.product = product;
		this.viewedAt = viewedAt;
	}

	@PrePersist
	@PreUpdate
	protected void onUpdate() {
		viewedAt = LocalDateTime.now();
	}

	public HistoryId getId() {
		return id;
	}

	public void setId(HistoryId id) {
		this.id = id;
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

	public LocalDateTime getViewedAt() {
		return viewedAt;
	}

	public void setViewedAt(LocalDateTime viewedAt) {
		this.viewedAt = viewedAt;
	}

	public static ProductViewHistoryEntityBuilder builder() {
		return new ProductViewHistoryEntityBuilder();
	}

	public static class ProductViewHistoryEntityBuilder {
		private HistoryId id;
		private UserEntity user;
		private ProductEntity product;
		private LocalDateTime viewedAt;

		public ProductViewHistoryEntityBuilder id(HistoryId id) {
			this.id = id;
			return this;
		}

		public ProductViewHistoryEntityBuilder user(UserEntity user) {
			this.user = user;
			return this;
		}

		public ProductViewHistoryEntityBuilder product(ProductEntity product) {
			this.product = product;
			return this;
		}

		public ProductViewHistoryEntityBuilder viewedAt(LocalDateTime viewedAt) {
			this.viewedAt = viewedAt;
			return this;
		}

		public ProductViewHistoryEntity build() {
			return new ProductViewHistoryEntity(id, user, product, viewedAt);
		}
	}

	@Embeddable
	public static class HistoryId implements Serializable {
		private UUID userId;
		private UUID productId;

		public HistoryId() {
		}

		public HistoryId(UUID userId, UUID productId) {
			this.userId = userId;
			this.productId = productId;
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

		@Override
		public boolean equals(Object other) {
			if (this == other)
				return true;
			if (other == null || getClass() != other.getClass())
				return false;
			HistoryId historyId = (HistoryId) other;
			if (userId != null ? !userId.equals(historyId.userId) : historyId.userId != null)
				return false;
			return productId != null ? productId.equals(historyId.productId) : historyId.productId == null;
		}

		@Override
		public int hashCode() {
			int result = userId != null ? userId.hashCode() : 0;
			result = 31 * result + (productId != null ? productId.hashCode() : 0);
			return result;
		}
	}
}

package com.atelie.ecommerce.infrastructure.persistence.marketing.entity;

import java.io.Serializable;
import java.time.LocalDateTime;

import lombok.*;

import jakarta.persistence.*;

import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;

@Entity
@Table(name = "product_favorites")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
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

	@PrePersist
	protected void onCreate() {
		if (createdAt == null)
			createdAt = LocalDateTime.now();
	}

	@Embeddable
	@Data
	@NoArgsConstructor
	@AllArgsConstructor
	public static class FavoriteId implements Serializable {
		private java.util.UUID userId;
		private java.util.UUID productId;
		private java.util.UUID variantId;
	}
}

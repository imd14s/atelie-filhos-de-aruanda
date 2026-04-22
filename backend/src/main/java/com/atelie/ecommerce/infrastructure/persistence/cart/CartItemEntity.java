package com.atelie.ecommerce.infrastructure.persistence.cart;

import java.time.LocalDateTime;
import java.util.UUID;

import lombok.*;

import jakarta.persistence.*;

import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;

@Entity
@Table(name = "cart_items")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CartItemEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id")
    private UUID itemId;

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

    @PrePersist
    protected void onAdded() {
        addedAt = LocalDateTime.now();
    }

    // Compatibility getters/setters
    public UUID getId() {
        return itemId;
    }

    public void setId(UUID itemId) {
        this.itemId = itemId;
    }
}

package com.atelie.ecommerce.infrastructure.persistence.subscription.entity;

import java.math.BigDecimal;
import java.util.UUID;

import lombok.*;

import jakarta.persistence.*;

import com.fasterxml.jackson.annotation.JsonIgnore;

@Entity
@Table(name = "subscription_items")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubscriptionItemEntity {

@Id
    @Column(name = "id")
    private UUID itemId;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subscription_id", nullable = false)
    private SubscriptionEntity subscription;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "product_id", nullable = false)
	private com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity product;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "variant_id")
	private com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity variant;

	@Column(nullable = false)
	private Integer quantity;

	@Column(name = "unit_price", nullable = false)
	private BigDecimal unitPrice;

    @PrePersist
    protected void onCreate() {
        if (itemId == null)
            itemId = UUID.randomUUID();
    }

    public UUID getItemId() { return itemId; }
    public void setItemId(UUID itemId) { this.itemId = itemId; }
    public SubscriptionEntity getSubscription() { return subscription; }
    public void setSubscription(SubscriptionEntity subscription) { this.subscription = subscription; }
    public com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity getProduct() { return product; }
    public void setProduct(com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity product) { this.product = product; }
    public com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity getVariant() { return variant; }
    public void setVariant(com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity variant) { this.variant = variant; }
    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }

    public static class SubscriptionItemEntityBuilder {
        private UUID itemId;
        private SubscriptionEntity subscription;
        private com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity product;
        private com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity variant;
        private Integer quantity;
        private BigDecimal unitPrice;

        public SubscriptionItemEntityBuilder itemId(UUID itemId) { this.itemId = itemId; return this; }
        public SubscriptionItemEntityBuilder subscription(SubscriptionEntity subscription) { this.subscription = subscription; return this; }
        public SubscriptionItemEntityBuilder product(com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity product) { this.product = product; return this; }
        public SubscriptionItemEntityBuilder variant(com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity variant) { this.variant = variant; return this; }
        public SubscriptionItemEntityBuilder quantity(Integer quantity) { this.quantity = quantity; return this; }
        public SubscriptionItemEntityBuilder unitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; return this; }

        public SubscriptionItemEntity build() {
            SubscriptionItemEntity entity = new SubscriptionItemEntity();
            entity.setItemId(itemId);
            entity.setSubscription(subscription);
            entity.setProduct(product);
            entity.setVariant(variant);
            entity.setQuantity(quantity);
            entity.setUnitPrice(unitPrice);
            return entity;
        }
    }

    public static SubscriptionItemEntityBuilder builder() {
        return new SubscriptionItemEntityBuilder();
    }
}

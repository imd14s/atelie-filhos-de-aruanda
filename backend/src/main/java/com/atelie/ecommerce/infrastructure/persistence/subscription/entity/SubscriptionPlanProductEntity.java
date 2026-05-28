package com.atelie.ecommerce.infrastructure.persistence.subscription.entity;

import java.math.BigDecimal;
import java.util.UUID;

import lombok.*;

import jakarta.persistence.*;

import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.fasterxml.jackson.annotation.JsonIgnore;

@Entity
@Table(name = "subscription_plan_products")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@ToString(exclude = "plan")
@EqualsAndHashCode(exclude = "plan")
public class SubscriptionPlanProductEntity {

	@EmbeddedId
	private SubscriptionPlanProductId planProductId;

	@JsonIgnore
	@ManyToOne(fetch = FetchType.LAZY)
	@MapsId("planId")
	@JoinColumn(name = "plan_id")
	private SubscriptionPlanEntity plan;

	@ManyToOne(fetch = FetchType.LAZY)
	@MapsId("productId")
	@JoinColumn(name = "product_id")
	private ProductEntity product;

	@Builder.Default
	@Column(nullable = false)
	private Integer quantity = 1;

	@Column(name = "price")
	private BigDecimal price;

	@Embeddable
	@Data
	@NoArgsConstructor
	@AllArgsConstructor
	public static class SubscriptionPlanProductId implements java.io.Serializable {
		private UUID planId;
		private UUID productId;
        public UUID getPlanId() { return planId; }
        public void setPlanId(UUID planId) { this.planId = planId; }
        public UUID getProductId() { return productId; }
        public void setProductId(UUID productId) { this.productId = productId; }
	}

    public SubscriptionPlanProductId getPlanProductId() { return planProductId; }
    public void setPlanProductId(SubscriptionPlanProductId planProductId) { this.planProductId = planProductId; }
    public SubscriptionPlanEntity getPlan() { return plan; }
    public void setPlan(SubscriptionPlanEntity plan) { this.plan = plan; }
    public ProductEntity getProduct() { return product; }
    public void setProduct(ProductEntity product) { this.product = product; }
    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }

    public static class SubscriptionPlanProductEntityBuilder {
        private SubscriptionPlanProductId planProductId;
        private SubscriptionPlanEntity plan;
        private ProductEntity product;
        private Integer quantity = 1;
        private BigDecimal price;

        public SubscriptionPlanProductEntityBuilder planProductId(SubscriptionPlanProductId planProductId) { this.planProductId = planProductId; return this; }
        public SubscriptionPlanProductEntityBuilder plan(SubscriptionPlanEntity plan) { this.plan = plan; return this; }
        public SubscriptionPlanProductEntityBuilder product(ProductEntity product) { this.product = product; return this; }
        public SubscriptionPlanProductEntityBuilder quantity(Integer quantity) { this.quantity = quantity; return this; }
        public SubscriptionPlanProductEntityBuilder price(BigDecimal price) { this.price = price; return this; }

        public SubscriptionPlanProductEntity build() {
            SubscriptionPlanProductEntity entity = new SubscriptionPlanProductEntity();
            entity.setPlanProductId(planProductId);
            entity.setPlan(plan);
            entity.setProduct(product);
            entity.setQuantity(quantity);
            entity.setPrice(price);
            return entity;
        }
    }

    public static SubscriptionPlanProductEntityBuilder builder() {
        return new SubscriptionPlanProductEntityBuilder();
    }
}

package com.atelie.ecommerce.infrastructure.persistence.subscription.entity;

import java.math.BigDecimal;
import java.util.UUID;

import lombok.*;

import jakarta.persistence.*;

import com.fasterxml.jackson.annotation.JsonIgnore;

@Entity
@Table(name = "subscription_frequency_rules")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@ToString(exclude = "plan")
@EqualsAndHashCode(exclude = "plan")
public class SubscriptionFrequencyRuleEntity {

    @Id
    @Column(name = "id")
    private UUID id;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "plan_id", nullable = false)
    private SubscriptionPlanEntity plan;

	@Column(nullable = false)
	private String frequency; // WEEKLY, BIWEEKLY, MONTHLY

	@Column(name = "discount_percentage")
	private BigDecimal discountPercentage;

    @PrePersist
    protected void onCreate() {
        if (id == null)
            id = UUID.randomUUID();
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public SubscriptionPlanEntity getPlan() { return plan; }
    public void setPlan(SubscriptionPlanEntity plan) { this.plan = plan; }
    public String getFrequency() { return frequency; }
    public void setFrequency(String frequency) { this.frequency = frequency; }
    public BigDecimal getDiscountPercentage() { return discountPercentage; }
    public void setDiscountPercentage(BigDecimal discountPercentage) { this.discountPercentage = discountPercentage; }

    public static class SubscriptionFrequencyRuleEntityBuilder {
        private UUID id;
        private SubscriptionPlanEntity plan;
        private String frequency;
        private BigDecimal discountPercentage;

        public SubscriptionFrequencyRuleEntityBuilder id(UUID id) { this.id = id; return this; }
        public SubscriptionFrequencyRuleEntityBuilder plan(SubscriptionPlanEntity plan) { this.plan = plan; return this; }
        public SubscriptionFrequencyRuleEntityBuilder frequency(String frequency) { this.frequency = frequency; return this; }
        public SubscriptionFrequencyRuleEntityBuilder discountPercentage(BigDecimal discountPercentage) { this.discountPercentage = discountPercentage; return this; }

        public SubscriptionFrequencyRuleEntity build() {
            SubscriptionFrequencyRuleEntity entity = new SubscriptionFrequencyRuleEntity();
            entity.setId(id);
            entity.setPlan(plan);
            entity.setFrequency(frequency);
            entity.setDiscountPercentage(discountPercentage);
            return entity;
        }
    }

    public static SubscriptionFrequencyRuleEntityBuilder builder() {
        return new SubscriptionFrequencyRuleEntityBuilder();
    }
}

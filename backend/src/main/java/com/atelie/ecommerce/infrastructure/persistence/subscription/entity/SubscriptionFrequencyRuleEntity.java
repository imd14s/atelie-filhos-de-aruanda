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
    private UUID ruleId;
 
    public UUID getId() {
        return ruleId;
    }

    public void setId(UUID id) {
        this.ruleId = id;
    }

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
        if (ruleId == null)
            ruleId = UUID.randomUUID();
    }
}

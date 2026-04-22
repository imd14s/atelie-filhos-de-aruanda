package com.atelie.ecommerce.infrastructure.persistence.subscription.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import lombok.*;

import jakarta.persistence.*;

import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;
import com.atelie.ecommerce.infrastructure.persistence.customer.entity.UserAddressEntity;

@Entity
@Table(name = "subscriptions")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubscriptionEntity {

@Id
    @Column(name = "id")
    private UUID subscriptionId;

	public UUID getId() {
		return subscriptionId;
	}

	public void setId(UUID id) {
		this.subscriptionId = id;
	}

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private UserEntity user;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "plan_id", nullable = false)
	private SubscriptionPlanEntity plan;

	@Column(nullable = false)
	private String frequency; // WEEKLY, BIWEEKLY, MONTHLY

	@Column(nullable = false)
	private String status; // ACTIVE, PAUSED, CANCELED

	@Column(name = "total_price", nullable = false)
	private BigDecimal totalPrice;

	@Column(name = "plan_name", nullable = false)
	private String planName;

	@Column(name = "next_billing_at", nullable = false)
	private LocalDateTime nextBillingAt;

	@Column(name = "last_billing_at")
	private LocalDateTime lastBillingAt;

	@Column(name = "card_token")
	private String cardToken;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "shipping_address_id")
	private UserAddressEntity shippingAddress;

	@Column(name = "current_period_start")
	private LocalDateTime currentPeriodStart;

	@Column(name = "current_period_end")
	private LocalDateTime currentPeriodEnd;

	@Builder.Default
	@Column(name = "cancel_at_period_end")
	private Boolean cancelAtPeriodEnd = false;

	@Column(name = "cancelled_at")
	private LocalDateTime cancelledAt;

	@Column(name = "payment_status")
	private String paymentStatus; // PENDING, APPROVED, FAILED

	@Column(name = "mercado_pago_subscription_id")
	private String mercadoPagoSubscriptionId;

	@Builder.Default
	@Column(name = "use_dynamic_address")
	private Boolean useDynamicAddress = true;

	@Column(name = "dynamic_address_id")
	private UUID dynamicAddressId;

	@Builder.Default
	@OneToMany(mappedBy = "subscription", cascade = CascadeType.ALL, orphanRemoval = true)
	private List<SubscriptionItemEntity> items = new ArrayList<>();

	@Column(name = "created_at")
	private LocalDateTime createdAt;

	@Column(name = "updated_at")
	private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        if (subscriptionId == null)
            subscriptionId = UUID.randomUUID();
		createdAt = LocalDateTime.now();
		updatedAt = LocalDateTime.now();
		if (status == null)
			status = "ACTIVE";
		if (currentPeriodStart == null)
			currentPeriodStart = LocalDateTime.now();
		if (cancelAtPeriodEnd == null)
			cancelAtPeriodEnd = false;
		if (useDynamicAddress == null)
			useDynamicAddress = true;
	}

	@PreUpdate
	protected void onUpdate() {
		updatedAt = LocalDateTime.now();
	}
}

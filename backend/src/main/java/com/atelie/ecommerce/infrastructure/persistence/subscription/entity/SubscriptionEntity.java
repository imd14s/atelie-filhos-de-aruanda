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
    private UUID id;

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
        if (id == null)
            id = UUID.randomUUID();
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

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UserEntity getUser() { return user; }
    public void setUser(UserEntity user) { this.user = user; }
    public SubscriptionPlanEntity getPlan() { return plan; }
    public void setPlan(SubscriptionPlanEntity plan) { this.plan = plan; }
    public String getFrequency() { return frequency; }
    public void setFrequency(String frequency) { this.frequency = frequency; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public BigDecimal getTotalPrice() { return totalPrice; }
    public void setTotalPrice(BigDecimal totalPrice) { this.totalPrice = totalPrice; }
    public String getPlanName() { return planName; }
    public void setPlanName(String planName) { this.planName = planName; }
    public LocalDateTime getNextBillingAt() { return nextBillingAt; }
    public void setNextBillingAt(LocalDateTime nextBillingAt) { this.nextBillingAt = nextBillingAt; }
    public LocalDateTime getLastBillingAt() { return lastBillingAt; }
    public void setLastBillingAt(LocalDateTime lastBillingAt) { this.lastBillingAt = lastBillingAt; }
    public String getCardToken() { return cardToken; }
    public void setCardToken(String cardToken) { this.cardToken = cardToken; }
    public UserAddressEntity getShippingAddress() { return shippingAddress; }
    public void setShippingAddress(UserAddressEntity shippingAddress) { this.shippingAddress = shippingAddress; }
    public LocalDateTime getCurrentPeriodStart() { return currentPeriodStart; }
    public void setCurrentPeriodStart(LocalDateTime currentPeriodStart) { this.currentPeriodStart = currentPeriodStart; }
    public LocalDateTime getCurrentPeriodEnd() { return currentPeriodEnd; }
    public void setCurrentPeriodEnd(LocalDateTime currentPeriodEnd) { this.currentPeriodEnd = currentPeriodEnd; }
    public Boolean getCancelAtPeriodEnd() { return cancelAtPeriodEnd; }
    public void setCancelAtPeriodEnd(Boolean cancelAtPeriodEnd) { this.cancelAtPeriodEnd = cancelAtPeriodEnd; }
    public LocalDateTime getCancelledAt() { return cancelledAt; }
    public void setCancelledAt(LocalDateTime cancelledAt) { this.cancelledAt = cancelledAt; }
    public String getPaymentStatus() { return paymentStatus; }
    public void setPaymentStatus(String paymentStatus) { this.paymentStatus = paymentStatus; }
    public String getMercadoPagoSubscriptionId() { return mercadoPagoSubscriptionId; }
    public void setMercadoPagoSubscriptionId(String mercadoPagoSubscriptionId) { this.mercadoPagoSubscriptionId = mercadoPagoSubscriptionId; }
    public Boolean getUseDynamicAddress() { return useDynamicAddress; }
    public void setUseDynamicAddress(Boolean useDynamicAddress) { this.useDynamicAddress = useDynamicAddress; }
    public UUID getDynamicAddressId() { return dynamicAddressId; }
    public void setDynamicAddressId(UUID dynamicAddressId) { this.dynamicAddressId = dynamicAddressId; }
    public List<SubscriptionItemEntity> getItems() { return items; }
    public void setItems(List<SubscriptionItemEntity> items) { this.items = items; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public static class SubscriptionEntityBuilder {
        private UUID id;
        private UserEntity user;
        private SubscriptionPlanEntity plan;
        private String frequency;
        private String status;
        private BigDecimal totalPrice;
        private String planName;
        private LocalDateTime nextBillingAt;
        private LocalDateTime lastBillingAt;
        private String cardToken;
        private UserAddressEntity shippingAddress;
        private LocalDateTime currentPeriodStart;
        private LocalDateTime currentPeriodEnd;
        private Boolean cancelAtPeriodEnd = false;
        private LocalDateTime cancelledAt;
        private String paymentStatus;
        private String mercadoPagoSubscriptionId;
        private Boolean useDynamicAddress = true;
        private UUID dynamicAddressId;
        private List<SubscriptionItemEntity> items = new ArrayList<>();
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;

        public SubscriptionEntityBuilder id(UUID id) { this.id = id; return this; }
        public SubscriptionEntityBuilder user(UserEntity user) { this.user = user; return this; }
        public SubscriptionEntityBuilder plan(SubscriptionPlanEntity plan) { this.plan = plan; return this; }
        public SubscriptionEntityBuilder frequency(String frequency) { this.frequency = frequency; return this; }
        public SubscriptionEntityBuilder status(String status) { this.status = status; return this; }
        public SubscriptionEntityBuilder totalPrice(BigDecimal totalPrice) { this.totalPrice = totalPrice; return this; }
        public SubscriptionEntityBuilder planName(String planName) { this.planName = planName; return this; }
        public SubscriptionEntityBuilder nextBillingAt(LocalDateTime nextBillingAt) { this.nextBillingAt = nextBillingAt; return this; }
        public SubscriptionEntityBuilder lastBillingAt(LocalDateTime lastBillingAt) { this.lastBillingAt = lastBillingAt; return this; }
        public SubscriptionEntityBuilder cardToken(String cardToken) { this.cardToken = cardToken; return this; }
        public SubscriptionEntityBuilder shippingAddress(UserAddressEntity shippingAddress) { this.shippingAddress = shippingAddress; return this; }
        public SubscriptionEntityBuilder currentPeriodStart(LocalDateTime currentPeriodStart) { this.currentPeriodStart = currentPeriodStart; return this; }
        public SubscriptionEntityBuilder currentPeriodEnd(LocalDateTime currentPeriodEnd) { this.currentPeriodEnd = currentPeriodEnd; return this; }
        public SubscriptionEntityBuilder cancelAtPeriodEnd(Boolean cancelAtPeriodEnd) { this.cancelAtPeriodEnd = cancelAtPeriodEnd; return this; }
        public SubscriptionEntityBuilder cancelledAt(LocalDateTime cancelledAt) { this.cancelledAt = cancelledAt; return this; }
        public SubscriptionEntityBuilder paymentStatus(String paymentStatus) { this.paymentStatus = paymentStatus; return this; }
        public SubscriptionEntityBuilder mercadoPagoSubscriptionId(String mercadoPagoSubscriptionId) { this.mercadoPagoSubscriptionId = mercadoPagoSubscriptionId; return this; }
        public SubscriptionEntityBuilder useDynamicAddress(Boolean useDynamicAddress) { this.useDynamicAddress = useDynamicAddress; return this; }
        public SubscriptionEntityBuilder dynamicAddressId(UUID dynamicAddressId) { this.dynamicAddressId = dynamicAddressId; return this; }
        public SubscriptionEntityBuilder items(List<SubscriptionItemEntity> items) { this.items = items; return this; }
        public SubscriptionEntityBuilder createdAt(LocalDateTime createdAt) { this.createdAt = createdAt; return this; }
        public SubscriptionEntityBuilder updatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; return this; }

        public SubscriptionEntity build() {
            SubscriptionEntity entity = new SubscriptionEntity();
            entity.setId(id);
            entity.setUser(user);
            entity.setPlan(plan);
            entity.setFrequency(frequency);
            entity.setStatus(status);
            entity.setTotalPrice(totalPrice);
            entity.setPlanName(planName);
            entity.setNextBillingAt(nextBillingAt);
            entity.setLastBillingAt(lastBillingAt);
            entity.setCardToken(cardToken);
            entity.setShippingAddress(shippingAddress);
            entity.setCurrentPeriodStart(currentPeriodStart);
            entity.setCurrentPeriodEnd(currentPeriodEnd);
            entity.setCancelAtPeriodEnd(cancelAtPeriodEnd);
            entity.setCancelledAt(cancelledAt);
            entity.setPaymentStatus(paymentStatus);
            entity.setMercadoPagoSubscriptionId(mercadoPagoSubscriptionId);
            entity.setUseDynamicAddress(useDynamicAddress);
            entity.setDynamicAddressId(dynamicAddressId);
            entity.setItems(items);
            entity.setCreatedAt(createdAt);
            entity.setUpdatedAt(updatedAt);
            return entity;
        }
    }

    public static SubscriptionEntityBuilder builder() {
        return new SubscriptionEntityBuilder();
    }
}

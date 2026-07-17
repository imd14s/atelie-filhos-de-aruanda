package com.atelie.ecommerce.infrastructure.persistence.subscription.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import jakarta.persistence.*;

@Entity
@Table(name = "subscription_customizations")
public class SubscriptionCustomizationEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	@Column(name = "id")
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "user_id", nullable = false)
	private com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity user;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "template_id", nullable = false)
	private SubscriptionPlanTemplateEntity template;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "plan_id", nullable = false)
	private SubscriptionPlanEntity plan;

	@Column(name = "selected_product_ids", columnDefinition = "TEXT")
	private String selectedProductIds;

	@Column(name = "frequency")
	private String frequency;

	@Column(name = "quantity")
	private Integer quantity = 1;

	@Column(name = "calculated_total")
	private BigDecimal calculatedTotal;

	@Column(name = "base_price")
	private BigDecimal basePrice;

	@Column(name = "discount_amount")
	private BigDecimal discountAmount;

	@Column(name = "shipping_cost")
	private BigDecimal shippingCost;

	@Enumerated(EnumType.STRING)
	@Column(name = "status")
	private SubscriptionCustomizationStatus status = SubscriptionCustomizationStatus.DRAFT;

	@Column(name = "notes")
	private String notes;

	@Column(name = "created_at")
	private LocalDateTime createdAt;

	@Column(name = "updated_at")
	private LocalDateTime updatedAt;

	public SubscriptionCustomizationEntity() {
	}

	@PrePersist
	protected void onCreate() {
		if (id == null)
			id = UUID.randomUUID();
		createdAt = LocalDateTime.now();
		updatedAt = LocalDateTime.now();
		if (status == null)
			status = SubscriptionCustomizationStatus.DRAFT;
	}

	@PreUpdate
	protected void onUpdate() {
		updatedAt = LocalDateTime.now();
	}

	public UUID getId() {
		return id;
	}

	public void setId(UUID id) {
		this.id = id;
	}

	public com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity getUser() {
		return user;
	}

	public void setUser(com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity user) {
		this.user = user;
	}

	public SubscriptionPlanTemplateEntity getTemplate() {
		return template;
	}

	public void setTemplate(SubscriptionPlanTemplateEntity template) {
		this.template = template;
	}

	public SubscriptionPlanEntity getPlan() {
		return plan;
	}

	public void setPlan(SubscriptionPlanEntity plan) {
		this.plan = plan;
	}

	public String getSelectedProductIds() {
		return selectedProductIds;
	}

	public void setSelectedProductIds(String selectedProductIds) {
		this.selectedProductIds = selectedProductIds;
	}

	public String getFrequency() {
		return frequency;
	}

	public void setFrequency(String frequency) {
		this.frequency = frequency;
	}

	public Integer getQuantity() {
		return quantity;
	}

	public void setQuantity(Integer quantity) {
		this.quantity = quantity;
	}

	public BigDecimal getCalculatedTotal() {
		return calculatedTotal;
	}

	public void setCalculatedTotal(BigDecimal calculatedTotal) {
		this.calculatedTotal = calculatedTotal;
	}

	public BigDecimal getBasePrice() {
		return basePrice;
	}

	public void setBasePrice(BigDecimal basePrice) {
		this.basePrice = basePrice;
	}

	public BigDecimal getDiscountAmount() {
		return discountAmount;
	}

	public void setDiscountAmount(BigDecimal discountAmount) {
		this.discountAmount = discountAmount;
	}

	public BigDecimal getShippingCost() {
		return shippingCost;
	}

	public void setShippingCost(BigDecimal shippingCost) {
		this.shippingCost = shippingCost;
	}

	public SubscriptionCustomizationStatus getStatus() {
		return status;
	}

	public void setStatus(SubscriptionCustomizationStatus status) {
		this.status = status;
	}

	public String getNotes() {
		return notes;
	}

	public void setNotes(String notes) {
		this.notes = notes;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(LocalDateTime createdAt) {
		this.createdAt = createdAt;
	}

	public LocalDateTime getUpdatedAt() {
		return updatedAt;
	}

	public void setUpdatedAt(LocalDateTime updatedAt) {
		this.updatedAt = updatedAt;
	}

	public enum SubscriptionCustomizationStatus {
		DRAFT, CONFIRMED, ACTIVE, CANCELLED
	}
}

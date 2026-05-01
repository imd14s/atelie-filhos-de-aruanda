package com.atelie.ecommerce.infrastructure.persistence.subscription.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import jakarta.persistence.*;

@Entity
@Table(name = "subscription_plan_templates")
public class SubscriptionPlanTemplateEntity {

@Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id")
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "plan_id", nullable = false)
    private SubscriptionPlanEntity plan;

	private Integer minProducts = 1;
	private Integer maxProducts = 10;

	@Column(name = "base_price")
	private BigDecimal basePrice;

	@Column(name = "pre_selected_product_ids", columnDefinition = "TEXT")
	private String preSelectedProductIds;

	@Column(name = "available_frequencies", columnDefinition = "TEXT")
	private String availableFrequencies;

	@Column(name = "allow_customization")
	private Boolean allowCustomization = true;

	@Column(name = "require_approval")
	private Boolean requireApproval = false;

	@Column(name = "description")
	private String description;

	@Column(nullable = false)
	private Boolean active = true;

	@Column(name = "created_at")
	private LocalDateTime createdAt;

	@Column(name = "updated_at")
	private LocalDateTime updatedAt;

	public SubscriptionPlanTemplateEntity() {
	}

	public SubscriptionPlanTemplateEntity(UUID id, SubscriptionPlanEntity plan, Integer minProducts,
			Integer maxProducts, BigDecimal basePrice, String preSelectedProductIds, String availableFrequencies,
			Boolean allowCustomization, Boolean requireApproval, String description, Boolean active,
			LocalDateTime createdAt, LocalDateTime updatedAt) {
		this.id = id;
		this.plan = plan;
		this.minProducts = minProducts != null ? minProducts : 1;
		this.maxProducts = maxProducts != null ? maxProducts : 10;
		this.basePrice = basePrice;
		this.preSelectedProductIds = preSelectedProductIds;
		this.availableFrequencies = availableFrequencies;
		this.allowCustomization = allowCustomization != null ? allowCustomization : true;
		this.requireApproval = requireApproval != null ? requireApproval : false;
		this.description = description;
		this.active = active != null ? active : true;
		this.createdAt = createdAt;
		this.updatedAt = updatedAt;
	}

	public UUID getId() {
		return id;
	}

	public void setId(UUID id) {
		this.id = id;
	}

	public SubscriptionPlanEntity getPlan() {
		return plan;
	}

	public void setPlan(SubscriptionPlanEntity plan) {
		this.plan = plan;
	}

	public Integer getMinProducts() {
		return minProducts;
	}

	public void setMinProducts(Integer minProducts) {
		this.minProducts = minProducts;
	}

	public Integer getMaxProducts() {
		return maxProducts;
	}

	public void setMaxProducts(Integer maxProducts) {
		this.maxProducts = maxProducts;
	}

	public BigDecimal getBasePrice() {
		return basePrice;
	}

	public void setBasePrice(BigDecimal basePrice) {
		this.basePrice = basePrice;
	}

	public String getPreSelectedProductIds() {
		return preSelectedProductIds;
	}

	public void setPreSelectedProductIds(String preSelectedProductIds) {
		this.preSelectedProductIds = preSelectedProductIds;
	}

	public String getAvailableFrequencies() {
		return availableFrequencies;
	}

	public void setAvailableFrequencies(String availableFrequencies) {
		this.availableFrequencies = availableFrequencies;
	}

	public Boolean getAllowCustomization() {
		return allowCustomization;
	}

	public void setAllowCustomization(Boolean allowCustomization) {
		this.allowCustomization = allowCustomization;
	}

	public Boolean getRequireApproval() {
		return requireApproval;
	}

	public void setRequireApproval(Boolean requireApproval) {
		this.requireApproval = requireApproval;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	public Boolean getActive() {
		return active;
	}

	public void setActive(Boolean active) {
		this.active = active;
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

	public static SubscriptionPlanTemplateEntityBuilder builder() {
		return new SubscriptionPlanTemplateEntityBuilder();
	}

	public static class SubscriptionPlanTemplateEntityBuilder {
		private UUID id;
		private SubscriptionPlanEntity plan;
		private Integer minProducts = 1;
		private Integer maxProducts = 10;
		private BigDecimal basePrice;
		private String preSelectedProductIds;
		private String availableFrequencies;
		private Boolean allowCustomization = true;
		private Boolean requireApproval = false;
		private String description;
		private Boolean active = true;
		private LocalDateTime createdAt;
		private LocalDateTime updatedAt;

		public SubscriptionPlanTemplateEntityBuilder id(UUID id) {
			this.id = id;
			return this;
		}

		public SubscriptionPlanTemplateEntityBuilder plan(SubscriptionPlanEntity plan) {
			this.plan = plan;
			return this;
		}

		public SubscriptionPlanTemplateEntityBuilder minProducts(Integer minProducts) {
			this.minProducts = minProducts;
			return this;
		}

		public SubscriptionPlanTemplateEntityBuilder maxProducts(Integer maxProducts) {
			this.maxProducts = maxProducts;
			return this;
		}

		public SubscriptionPlanTemplateEntityBuilder basePrice(BigDecimal basePrice) {
			this.basePrice = basePrice;
			return this;
		}

		public SubscriptionPlanTemplateEntityBuilder preSelectedProductIds(String preSelectedProductIds) {
			this.preSelectedProductIds = preSelectedProductIds;
			return this;
		}

		public SubscriptionPlanTemplateEntityBuilder availableFrequencies(String availableFrequencies) {
			this.availableFrequencies = availableFrequencies;
			return this;
		}

		public SubscriptionPlanTemplateEntityBuilder allowCustomization(Boolean allowCustomization) {
			this.allowCustomization = allowCustomization;
			return this;
		}

		public SubscriptionPlanTemplateEntityBuilder requireApproval(Boolean requireApproval) {
			this.requireApproval = requireApproval;
			return this;
		}

		public SubscriptionPlanTemplateEntityBuilder description(String description) {
			this.description = description;
			return this;
		}

		public SubscriptionPlanTemplateEntityBuilder active(Boolean active) {
			this.active = active;
			return this;
		}

		public SubscriptionPlanTemplateEntityBuilder createdAt(LocalDateTime createdAt) {
			this.createdAt = createdAt;
			return this;
		}

		public SubscriptionPlanTemplateEntityBuilder updatedAt(LocalDateTime updatedAt) {
			this.updatedAt = updatedAt;
			return this;
		}

		public SubscriptionPlanTemplateEntity build() {
			return new SubscriptionPlanTemplateEntity(id, plan, minProducts, maxProducts, basePrice,
					preSelectedProductIds, availableFrequencies, allowCustomization, requireApproval, description,
					active, createdAt, updatedAt);
		}
	}

    @PrePersist
    protected void onCreate() {
        if (id == null)
            id = UUID.randomUUID();
		createdAt = LocalDateTime.now();
		updatedAt = LocalDateTime.now();
		if (active == null)
			active = true;
	}

	@PreUpdate
	protected void onUpdate() {
		updatedAt = LocalDateTime.now();
	}
}

package com.atelie.ecommerce.application.dto.subscription;

import java.util.List;
import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

public class SubscriptionCustomizationRequest {

	@NotNull(message = "ID do template é obrigatório")
	private UUID templateId;

	@NotNull(message = "ID do plano é obrigatório")
	private UUID planId;

	@NotEmpty(message = "Seleção de produtos é obrigatória")
	private List<UUID> selectedProductIds;

	@NotBlank(message = "Frequência é obrigatória")
	private String frequency;

	private Integer quantity = 1;

	private String notes;

	public SubscriptionCustomizationRequest() {
	}

	public static SubscriptionCustomizationRequest builder() {
		return new SubscriptionCustomizationRequest();
	}

	public SubscriptionCustomizationRequest build() {
		return this;
	}

	public UUID getTemplateId() {
		return templateId;
	}

	public SubscriptionCustomizationRequest templateId(UUID templateId) {
		this.templateId = templateId;
		return this;
	}

	public void setTemplateId(UUID templateId) {
		this.templateId = templateId;
	}

	public UUID getPlanId() {
		return planId;
	}

	public SubscriptionCustomizationRequest planId(UUID planId) {
		this.planId = planId;
		return this;
	}

	public void setPlanId(UUID planId) {
		this.planId = planId;
	}

	public List<UUID> getSelectedProductIds() {
		return selectedProductIds;
	}

	public SubscriptionCustomizationRequest selectedProductIds(List<UUID> selectedProductIds) {
		this.selectedProductIds = selectedProductIds;
		return this;
	}

	public void setSelectedProductIds(List<UUID> selectedProductIds) {
		this.selectedProductIds = selectedProductIds;
	}

	public String getFrequency() {
		return frequency;
	}

	public SubscriptionCustomizationRequest frequency(String frequency) {
		this.frequency = frequency;
		return this;
	}

	public void setFrequency(String frequency) {
		this.frequency = frequency;
	}

	public Integer getQuantity() {
		return quantity;
	}

	public SubscriptionCustomizationRequest quantity(Integer quantity) {
		this.quantity = quantity;
		return this;
	}

	public void setQuantity(Integer quantity) {
		this.quantity = quantity;
	}

	public String getNotes() {
		return notes;
	}

	public SubscriptionCustomizationRequest notes(String notes) {
		this.notes = notes;
		return this;
	}

	public void setNotes(String notes) {
		this.notes = notes;
	}
}

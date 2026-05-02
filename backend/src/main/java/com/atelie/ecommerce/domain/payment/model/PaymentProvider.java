package com.atelie.ecommerce.domain.payment.model;

import java.time.LocalDateTime;
import java.util.UUID;

public class PaymentProvider {
	private UUID id;
	private String name;
	private boolean enabled;
	private InstallmentConfig installments;
	private LocalDateTime createdAt;
	private LocalDateTime updatedAt;

	public PaymentProvider() {
	}

	public PaymentProvider(UUID id, String name, boolean enabled, InstallmentConfig installments,
			LocalDateTime createdAt, LocalDateTime updatedAt) {
		this.id = id;
		this.name = name;
		this.enabled = enabled;
		this.installments = installments;
		this.createdAt = createdAt;
		this.updatedAt = updatedAt;
	}

	public UUID getId() {
		return id;
	}

	public void setId(UUID id) {
		this.id = id;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public boolean isEnabled() {
		return enabled;
	}

	public void setEnabled(boolean enabled) {
		this.enabled = enabled;
	}

	public InstallmentConfig getInstallments() {
		return installments;
	}

	public void setInstallments(InstallmentConfig installments) {
		this.installments = installments;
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

	public String getTitle() {
		return name;
	}

	public void setTitle(String title) {
		this.name = title;
	}

	public static PaymentProviderBuilder builder() {
		return new PaymentProviderBuilder();
	}

	public static class PaymentProviderBuilder {
		private UUID id;
		private String name;
		private boolean enabled;
		private InstallmentConfig installments;
		private LocalDateTime createdAt;
		private LocalDateTime updatedAt;

		public PaymentProviderBuilder id(UUID id) {
			this.id = id;
			return this;
		}

		public PaymentProviderBuilder name(String name) {
			this.name = name;
			return this;
		}

		public PaymentProviderBuilder enabled(boolean enabled) {
			this.enabled = enabled;
			return this;
		}

		public PaymentProviderBuilder installments(InstallmentConfig installments) {
			this.installments = installments;
			return this;
		}

		public PaymentProviderBuilder createdAt(LocalDateTime createdAt) {
			this.createdAt = createdAt;
			return this;
		}

		public PaymentProviderBuilder updatedAt(LocalDateTime updatedAt) {
			this.updatedAt = updatedAt;
			return this;
		}

		public PaymentProvider build() {
			return new PaymentProvider(id, name, enabled, installments, createdAt, updatedAt);
		}
	}
}

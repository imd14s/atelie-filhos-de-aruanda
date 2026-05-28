package com.atelie.ecommerce.domain.marketing.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

public class ProductSubscription {
	private UUID subscriptionId;
	private UUID userId;
	private UUID productId;
	private Integer frequencyDays;
	private LocalDate nextDelivery;
	private String status;
	private BigDecimal price;
	private LocalDateTime createdAt;
	private LocalDateTime updatedAt;

	public ProductSubscription() {
	}

	public ProductSubscription(UUID subscriptionId, UUID userId, UUID productId, Integer frequencyDays,
			LocalDate nextDelivery, String status, BigDecimal price, LocalDateTime createdAt, LocalDateTime updatedAt) {
		this.subscriptionId = subscriptionId;
		this.userId = userId;
		this.productId = productId;
		this.frequencyDays = frequencyDays;
		this.nextDelivery = nextDelivery;
		this.status = status;
		this.price = price;
		this.createdAt = createdAt;
		this.updatedAt = updatedAt;
	}

	public UUID getSubscriptionId() {
		return subscriptionId;
	}

	public void setSubscriptionId(UUID subscriptionId) {
		this.subscriptionId = subscriptionId;
	}

	public UUID getUserId() {
		return userId;
	}

	public void setUserId(UUID userId) {
		this.userId = userId;
	}

	public UUID getProductId() {
		return productId;
	}

	public void setProductId(UUID productId) {
		this.productId = productId;
	}

	public Integer getFrequencyDays() {
		return frequencyDays;
	}

	public void setFrequencyDays(Integer frequencyDays) {
		this.frequencyDays = frequencyDays;
	}

	public LocalDate getNextDelivery() {
		return nextDelivery;
	}

	public void setNextDelivery(LocalDate nextDelivery) {
		this.nextDelivery = nextDelivery;
	}

	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}

	public BigDecimal getPrice() {
		return price;
	}

	public void setPrice(BigDecimal price) {
		this.price = price;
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

	public UUID getId() {
		return subscriptionId;
	}

	public static ProductSubscriptionBuilder builder() {
		return new ProductSubscriptionBuilder();
	}

	public static class ProductSubscriptionBuilder {
		private UUID subscriptionId;
		private UUID userId;
		private UUID productId;
		private Integer frequencyDays;
		private LocalDate nextDelivery;
		private String status;
		private BigDecimal price;
		private LocalDateTime createdAt;
		private LocalDateTime updatedAt;

		public ProductSubscriptionBuilder subscriptionId(UUID subscriptionId) {
			this.subscriptionId = subscriptionId;
			return this;
		}

		public ProductSubscriptionBuilder userId(UUID userId) {
			this.userId = userId;
			return this;
		}

		public ProductSubscriptionBuilder productId(UUID productId) {
			this.productId = productId;
			return this;
		}

		public ProductSubscriptionBuilder frequencyDays(Integer frequencyDays) {
			this.frequencyDays = frequencyDays;
			return this;
		}

		public ProductSubscriptionBuilder nextDelivery(LocalDate nextDelivery) {
			this.nextDelivery = nextDelivery;
			return this;
		}

		public ProductSubscriptionBuilder status(String status) {
			this.status = status;
			return this;
		}

		public ProductSubscriptionBuilder price(BigDecimal price) {
			this.price = price;
			return this;
		}

		public ProductSubscriptionBuilder createdAt(LocalDateTime createdAt) {
			this.createdAt = createdAt;
			return this;
		}

		public ProductSubscriptionBuilder updatedAt(LocalDateTime updatedAt) {
			this.updatedAt = updatedAt;
			return this;
		}

		public ProductSubscription build() {
			return new ProductSubscription(subscriptionId, userId, productId, frequencyDays, nextDelivery, status,
					price, createdAt, updatedAt);
		}
	}
}

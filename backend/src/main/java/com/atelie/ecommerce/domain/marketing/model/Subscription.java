package com.atelie.ecommerce.domain.marketing.model;

import java.time.LocalDateTime;
import java.util.UUID;

public class Subscription {
	private UUID id;
	private UUID userId;
	private String planName;
	private SubscriptionStatus status;
	private MarketingSubscriptionFrequency frequency;
	private LocalDateTime nextBillingAt;
	private LocalDateTime createdAt;

    public Subscription() {}

    public Subscription(UUID id, UUID userId, String planName, SubscriptionStatus status, 
                        MarketingSubscriptionFrequency frequency, LocalDateTime nextBillingAt, 
                        LocalDateTime createdAt) {
        this.id = id;
        this.userId = userId;
        this.planName = planName;
        this.status = status;
        this.frequency = frequency;
        this.nextBillingAt = nextBillingAt;
        this.createdAt = createdAt;
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public String getPlanName() { return planName; }
    public void setPlanName(String planName) { this.planName = planName; }
    public SubscriptionStatus getStatus() { return status; }
    public void setStatus(SubscriptionStatus status) { this.status = status; }
    public MarketingSubscriptionFrequency getFrequency() { return frequency; }
    public void setFrequency(MarketingSubscriptionFrequency frequency) { this.frequency = frequency; }
    public LocalDateTime getNextBillingAt() { return nextBillingAt; }
    public void setNextBillingAt(LocalDateTime nextBillingAt) { this.nextBillingAt = nextBillingAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public static class SubscriptionBuilder {
        private UUID id;
        private UUID userId;
        private String planName;
        private SubscriptionStatus status;
        private MarketingSubscriptionFrequency frequency;
        private LocalDateTime nextBillingAt;
        private LocalDateTime createdAt;

        public SubscriptionBuilder id(UUID id) { this.id = id; return this; }
        public SubscriptionBuilder userId(UUID userId) { this.userId = userId; return this; }
        public SubscriptionBuilder planName(String planName) { this.planName = planName; return this; }
        public SubscriptionBuilder status(SubscriptionStatus status) { this.status = status; return this; }
        public SubscriptionBuilder frequency(MarketingSubscriptionFrequency frequency) { this.frequency = frequency; return this; }
        public SubscriptionBuilder nextBillingAt(LocalDateTime nextBillingAt) { this.nextBillingAt = nextBillingAt; return this; }
        public SubscriptionBuilder createdAt(LocalDateTime createdAt) { this.createdAt = createdAt; return this; }

        public Subscription build() {
            return new Subscription(id, userId, planName, status, frequency, nextBillingAt, createdAt);
        }
    }

    public static SubscriptionBuilder builder() {
        return new SubscriptionBuilder();
    }

	public enum SubscriptionStatus {
		ACTIVE, PAUSED, CANCELLED, EXPIRED
	}

	public enum MarketingSubscriptionFrequency {
		WEEKLY, MONTHLY
	}
}

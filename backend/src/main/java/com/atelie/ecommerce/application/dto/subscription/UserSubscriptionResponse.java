package com.atelie.ecommerce.application.dto.subscription;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;

public record UserSubscriptionResponse(
    @JsonProperty("id") UUID id,
    UUID planId,
    String planName,
    String frequency,
    String status,
    BigDecimal totalPrice,
    LocalDateTime nextBillingAt,
    LocalDateTime lastBillingAt,
    LocalDateTime createdAt,
    LocalDateTime updatedAt,
    Boolean cancelAtPeriodEnd,
    LocalDateTime cancelledAt,
    String paymentStatus,
    List<UserSubscriptionItemResponse> items
) {
    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private UUID id;
        private UUID planId;
        private String planName;
        private String frequency;
        private String status;
        private BigDecimal totalPrice;
        private LocalDateTime nextBillingAt;
        private LocalDateTime lastBillingAt;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
        private Boolean cancelAtPeriodEnd;
        private LocalDateTime cancelledAt;
        private String paymentStatus;
        private List<UserSubscriptionItemResponse> items;

        public Builder id(UUID id) { this.id = id; return this; }
        public Builder planId(UUID planId) { this.planId = planId; return this; }
        public Builder planName(String planName) { this.planName = planName; return this; }
        public Builder frequency(String frequency) { this.frequency = frequency; return this; }
        public Builder status(String status) { this.status = status; return this; }
        public Builder totalPrice(BigDecimal totalPrice) { this.totalPrice = totalPrice; return this; }
        public Builder nextBillingAt(LocalDateTime nextBillingAt) { this.nextBillingAt = nextBillingAt; return this; }
        public Builder lastBillingAt(LocalDateTime lastBillingAt) { this.lastBillingAt = lastBillingAt; return this; }
        public Builder createdAt(LocalDateTime createdAt) { this.createdAt = createdAt; return this; }
        public Builder updatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; return this; }
        public Builder cancelAtPeriodEnd(Boolean cancelAtPeriodEnd) { this.cancelAtPeriodEnd = cancelAtPeriodEnd; return this; }
        public Builder cancelledAt(LocalDateTime cancelledAt) { this.cancelledAt = cancelledAt; return this; }
        public Builder paymentStatus(String paymentStatus) { this.paymentStatus = paymentStatus; return this; }
        public Builder items(List<UserSubscriptionItemResponse> items) { this.items = items; return this; }

        public UserSubscriptionResponse build() {
            return new UserSubscriptionResponse(id, planId, planName, frequency, status, totalPrice, nextBillingAt, lastBillingAt, createdAt, updatedAt, cancelAtPeriodEnd, cancelledAt, paymentStatus, items);
        }
    }
}

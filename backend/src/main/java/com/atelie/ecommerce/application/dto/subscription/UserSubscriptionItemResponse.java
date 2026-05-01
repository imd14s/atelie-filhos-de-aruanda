package com.atelie.ecommerce.application.dto.subscription;

import java.math.BigDecimal;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;

public record UserSubscriptionItemResponse(
    @JsonProperty("id") UUID id,
    UUID productId,
    UUID productVariantId,
    String productName,
    Integer quantity,
    BigDecimal unitPrice
) {
    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private UUID id;
        private UUID productId;
        private UUID productVariantId;
        private String productName;
        private Integer quantity;
        private BigDecimal unitPrice;

        public Builder id(UUID id) { this.id = id; return this; }
        public Builder productId(UUID productId) { this.productId = productId; return this; }
        public Builder productVariantId(UUID productVariantId) { this.productVariantId = productVariantId; return this; }
        public Builder productName(String productName) { this.productName = productName; return this; }
        public Builder quantity(Integer quantity) { this.quantity = quantity; return this; }
        public Builder unitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; return this; }

        public UserSubscriptionItemResponse build() {
            return new UserSubscriptionItemResponse(id, productId, productVariantId, productName, quantity, unitPrice);
        }
    }
}

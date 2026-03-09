package com.atelie.ecommerce.api.subscription.dto;

import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;
import java.util.UUID;

@Data
@Builder
public class UserSubscriptionItemResponse {
    private UUID id;
    private UUID productId;
    private UUID productVariantId;
    private String productName;
    private Integer quantity;
    private BigDecimal unitPrice;
}

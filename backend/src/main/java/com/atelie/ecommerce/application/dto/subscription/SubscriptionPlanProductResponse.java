package com.atelie.ecommerce.application.dto.subscription;

import lombok.Builder;
import lombok.Data;
import java.util.UUID;

@Data
@Builder
public class SubscriptionPlanProductResponse {
    private UUID id;
    private UUID productId;
    private String productName;
    private Integer quantity;
}

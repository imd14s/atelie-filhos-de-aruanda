package com.atelie.ecommerce.application.dto.subscription;

import java.util.UUID;
import lombok.Builder;
import lombok.Data;



@Data
@Builder
public class SubscriptionPlanProductResponse {
    private UUID id;
    private UUID productId;
    private String productName;
    private Integer quantity;
}

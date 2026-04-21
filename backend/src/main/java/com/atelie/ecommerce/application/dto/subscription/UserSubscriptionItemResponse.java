package com.atelie.ecommerce.application.dto.subscription;

import java.math.BigDecimal;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;



@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserSubscriptionItemResponse {
    private UUID id;
    private UUID productId;
    private UUID productVariantId;
    private String productName;
    private Integer quantity;
    private BigDecimal unitPrice;
}

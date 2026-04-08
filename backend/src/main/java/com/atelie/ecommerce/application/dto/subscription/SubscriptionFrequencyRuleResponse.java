package com.atelie.ecommerce.application.dto.subscription;

import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;
import java.util.UUID;

@Data
@Builder
public class SubscriptionFrequencyRuleResponse {
    private UUID id;
    private String frequency;
    private BigDecimal discountPercentage;
}

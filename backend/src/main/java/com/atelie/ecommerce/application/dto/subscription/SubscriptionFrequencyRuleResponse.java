package com.atelie.ecommerce.application.dto.subscription;

import java.math.BigDecimal;
import java.util.UUID;
import lombok.Builder;
import lombok.Data;



@Data
@Builder
public class SubscriptionFrequencyRuleResponse {
    private UUID id;
    private String frequency;
    private BigDecimal discountPercentage;
}

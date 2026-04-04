package com.atelie.ecommerce.domain.shipping.model;

import lombok.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ShippingProvider {
    private UUID id;
    private String name;
    private boolean enabled;
    private ShippingConfig config;
    private ShippingRuleSet rules;
    private ShippingHeaders headers;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

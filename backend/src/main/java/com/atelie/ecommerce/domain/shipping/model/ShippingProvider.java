package com.atelie.ecommerce.domain.shipping.model;

import lombok.*;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ShippingProvider {
    private UUID id;
    private String name;
    private boolean enabled;
    private Map<String, Object> config;
    private Map<String, Object> rules;
    private Map<String, Object> headers;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

package com.atelie.ecommerce.api.settings.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Data
@Builder
public class PaymentProviderResponse {
    private UUID id;
    private String name;
    private boolean enabled;
    private Map<String, Object> config;
    private Map<String, Object> installments;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

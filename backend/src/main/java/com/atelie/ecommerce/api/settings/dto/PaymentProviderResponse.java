package com.atelie.ecommerce.api.settings.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentProviderResponse {
    private UUID id;
    private String name;
    private boolean enabled;
    private PaymentConfigResponse config;
    private InstallmentConfigResponse installments;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

package com.atelie.ecommerce.application.dto.settings;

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
    private InstallmentConfigResponse installments;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

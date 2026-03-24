package com.atelie.ecommerce.domain.payment.model;

import lombok.*;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentProvider {
    private UUID id;
    private String name;
    private boolean enabled;
    private Map<String, Object> config;
    private Map<String, Object> installments;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

package com.atelie.ecommerce.domain.payment.model;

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
public class PaymentProvider {
    private UUID id;
    private String name;
    private boolean enabled;
    private PaymentConfig config;
    private InstallmentConfig installments;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

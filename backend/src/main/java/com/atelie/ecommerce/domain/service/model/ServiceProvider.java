package com.atelie.ecommerce.domain.service.model;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Modelo de domínio para Provedores de Serviço.
 * Representa a entidade de negócio independente de infraestrutura ou persistência.
 */
public record ServiceProvider(
    UUID id,
    ServiceType serviceType,
    String code,
    String name,
    boolean enabled,
    int priority,
    String driverKey,
    boolean healthEnabled,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {
}

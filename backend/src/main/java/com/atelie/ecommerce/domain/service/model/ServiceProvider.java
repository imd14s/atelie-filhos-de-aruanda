package com.atelie.ecommerce.domain.service.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Modelo de domínio para Provedores de Serviço.
 * Representa a entidade de negócio independente de infraestrutura ou persistência.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ServiceProvider {
    private UUID id;
    private ServiceType serviceType;
    private String code;
    private String name;
    private boolean enabled;
    private int priority;
    private String driverKey;
    private boolean healthEnabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

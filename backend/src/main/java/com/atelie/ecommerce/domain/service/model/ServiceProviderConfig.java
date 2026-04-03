package com.atelie.ecommerce.domain.service.model;

import lombok.Builder;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
public class ServiceProviderConfig {
    private UUID id;
    private UUID providerId;
    private String environment;
    private Integer version;
    private boolean active;
    private String providerCode;
    private String secretsRef;
    private String configJson;
    private LocalDateTime updatedAt;
}

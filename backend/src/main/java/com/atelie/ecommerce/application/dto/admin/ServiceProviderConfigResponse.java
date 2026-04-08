package com.atelie.ecommerce.application.dto.admin;

import lombok.Builder;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
public class ServiceProviderConfigResponse {
    private UUID id;
    private UUID providerId;
    private String environment;
    private int version;
    private boolean active;
    private String providerCode;
    private LocalDateTime updatedAt;
    private String configJson;
    private boolean hasConfiguration;
}

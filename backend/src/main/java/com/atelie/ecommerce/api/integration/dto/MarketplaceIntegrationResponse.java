package com.atelie.ecommerce.api.integration.dto;

import lombok.Builder;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
public class MarketplaceIntegrationResponse {
    private UUID id;
    private String provider;
    private String accountName;
    private String externalSellerId;
    private boolean active;
    private boolean configured;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

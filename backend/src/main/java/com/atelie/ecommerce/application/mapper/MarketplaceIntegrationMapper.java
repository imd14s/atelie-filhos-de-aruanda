package com.atelie.ecommerce.application.mapper;

import com.atelie.ecommerce.domain.integration.model.MarketplaceIntegration;
import com.atelie.ecommerce.infrastructure.persistence.integration.entity.MarketplaceIntegrationEntity;

public class MarketplaceIntegrationMapper {

    public static MarketplaceIntegration toDomain(MarketplaceIntegrationEntity entity) {
        if (entity == null) return null;
        return MarketplaceIntegration.builder()
                .id(entity.getId())
                .provider(entity.getProvider())
                .accountName(entity.getAccountName())
                .externalSellerId(entity.getExternalSellerId())
                .active(entity.isActive())
                .configured(entity.getEncryptedCredentials() != null && !entity.getEncryptedCredentials().isBlank())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }
}

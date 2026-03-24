package com.atelie.ecommerce.api.admin.dto;

import com.atelie.ecommerce.infrastructure.persistence.feature.FeatureFlagEntity;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
public class FeatureFlagResponse {
    private UUID id;
    private String flagKey;
    private boolean enabled;
    private String valueJson;
    private LocalDateTime updatedAt;

    public static FeatureFlagResponse fromEntity(FeatureFlagEntity entity) {
        if (entity == null) return null;
        return FeatureFlagResponse.builder()
                .id(entity.getId())
                .flagKey(entity.getFlagKey())
                .enabled(entity.isEnabled())
                .valueJson(entity.getValueJson())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }
}

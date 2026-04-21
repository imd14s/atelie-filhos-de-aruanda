package com.atelie.ecommerce.domain.feature.model;

import java.time.LocalDateTime;
import java.util.UUID;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class FeatureFlag {
    private UUID id;
    private String flagKey;
    private boolean enabled;
    private String valueJson;
    private LocalDateTime updatedAt;
}

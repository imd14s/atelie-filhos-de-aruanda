package com.atelie.ecommerce.application.dto.marketing;

import com.atelie.ecommerce.domain.marketing.model.AbandonedCartConfig;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;



public record AbandonedCartConfigResponse(
    UUID id,
    Boolean enabled,
    List<?> triggers,
    Object metadata,
    LocalDateTime updatedAt
) {
    public static AbandonedCartConfigResponse fromDomain(AbandonedCartConfig domain) {
        return new AbandonedCartConfigResponse(
            domain.getId(),
            domain.getEnabled(),
            domain.getTriggers(),
            domain.getMetadata(),
            domain.getUpdatedAt()
        );
    }
}

package com.atelie.ecommerce.api.admin.dto;

import com.atelie.ecommerce.domain.service.model.ServiceType;
import java.time.LocalDateTime;
import java.util.UUID;

public record ServiceRoutingRuleResponse(
        UUID id,
        ServiceType serviceType,
        String matchJson,
        String actionsJson,
        Integer priority,
        boolean enabled,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}

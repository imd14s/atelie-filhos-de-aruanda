package com.atelie.ecommerce.application.dto.admin;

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

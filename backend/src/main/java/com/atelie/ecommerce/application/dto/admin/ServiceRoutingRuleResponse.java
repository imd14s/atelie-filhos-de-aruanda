package com.atelie.ecommerce.application.dto.admin;


import java.time.LocalDateTime;
import java.util.UUID;
import com.atelie.ecommerce.domain.service.model.ServiceType;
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

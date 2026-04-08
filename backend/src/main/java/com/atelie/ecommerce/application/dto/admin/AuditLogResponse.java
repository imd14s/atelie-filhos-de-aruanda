package com.atelie.ecommerce.application.dto.admin;

public record AuditLogResponse(
        String id,
        String action,
        String resource,
        String resourceId,
        String details,
        PerformedBy performedBy,
        String timestamp,
        String tenantId) {
}

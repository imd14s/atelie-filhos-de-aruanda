package com.atelie.ecommerce.api.admin.dto;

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

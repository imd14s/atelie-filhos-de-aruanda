package com.atelie.ecommerce.domain.audit.model;

import java.time.LocalDateTime;
import java.util.UUID;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class AuditLog {
    private UUID id;
    private AuditAction action;
    private AuditResource resource;
    private String resourceId;
    private String details;
    private String performedByUserId;
    private String performedByUserName;
    private String performedByUserEmail;
    private String tenantId;
    private LocalDateTime timestamp;
}

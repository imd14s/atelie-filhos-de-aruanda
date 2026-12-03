package com.atelie.ecommerce.api.admin.mapper;

import org.springframework.stereotype.Component;

import com.atelie.ecommerce.application.dto.admin.AuditLogResponse;
import com.atelie.ecommerce.application.dto.admin.PerformedBy;
import com.atelie.ecommerce.domain.audit.model.AuditLog;

@Component
public class AuditMapper {

    public AuditLogResponse toResponse(AuditLog model) {
        if (model == null) return null;
        return new AuditLogResponse(
            model.getId().toString(), 
            model.getAction().name(), 
            model.getResource().name(),
            model.getResourceId(), 
            model.getDetails(), 
            new PerformedBy(
                model.getPerformedByUserId(),
                model.getPerformedByUserName(), 
                model.getPerformedByUserEmail(),
                model.getPerformedByUserPhone()
            ),
            model.getTimestamp() != null ? model.getTimestamp().toString() : null, 
            model.getTenantId()
        );
    }
}

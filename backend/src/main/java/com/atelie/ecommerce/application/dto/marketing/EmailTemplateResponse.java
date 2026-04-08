package com.atelie.ecommerce.application.dto.marketing;

import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import com.atelie.ecommerce.domain.marketing.model.EmailTemplate;
import java.time.LocalDateTime;
import java.util.UUID;

public record EmailTemplateResponse(
    UUID id,
    String name,
    String subject,
    String content,
    UUID signatureId,
    AutomationType automationType,
    String automationDescription,
    boolean isActive,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {
    public static EmailTemplateResponse fromDomain(EmailTemplate domain) {
        return new EmailTemplateResponse(
            domain.getId(),
            domain.getName(),
            domain.getSubject(),
            domain.getContent(),
            domain.getSignatureId(),
            domain.getAutomationType(),
            domain.getAutomationDescription(),
            domain.isActive(),
            domain.getCreatedAt(),
            domain.getUpdatedAt()
        );
    }
}

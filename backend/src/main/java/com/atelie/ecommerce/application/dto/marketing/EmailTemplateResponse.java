package com.atelie.ecommerce.application.dto.marketing;

import java.time.LocalDateTime;
import java.util.UUID;

import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import com.atelie.ecommerce.domain.marketing.model.EmailTemplate;

public record EmailTemplateResponse(UUID id, String name, String subject, String content, UUID signatureId,
		AutomationType automationType, String automationDescription, boolean active, LocalDateTime createdAt,
		LocalDateTime updatedAt, String preheader) {
	public static EmailTemplateResponse fromDomain(EmailTemplate domain) {
		return new EmailTemplateResponse(domain.getId(), domain.getName(), domain.getSubject(), domain.getContent(),
				domain.getSignatureId(), domain.getAutomationType(), domain.getAutomationDescription(),
				domain.isActive(), domain.getCreatedAt(), domain.getUpdatedAt(), domain.getPreheader());
	}
}

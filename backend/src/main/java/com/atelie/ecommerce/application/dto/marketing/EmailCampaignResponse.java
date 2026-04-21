package com.atelie.ecommerce.application.dto.marketing;

import java.time.LocalDateTime;
import java.util.UUID;

import com.atelie.ecommerce.domain.marketing.model.EmailCampaign;
import com.atelie.ecommerce.domain.marketing.model.EmailCampaign.CampaignStatus;



public record EmailCampaignResponse(
    UUID id,
    String name,
    String subject,
    String content,
    CampaignStatus status,
    Integer totalRecipients,
    Integer sentCount,
    String audience,
    UUID signatureId,
    LocalDateTime scheduledAt,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {
    public static EmailCampaignResponse fromDomain(EmailCampaign domain) {
        return new EmailCampaignResponse(
            domain.getId(),
            domain.getName(),
            domain.getSubject(),
            domain.getContent(),
            domain.getStatus(),
            domain.getTotalRecipients(),
            domain.getSentCount(),
            domain.getAudience(),
            domain.getSignatureId(),
            domain.getScheduledAt(),
            domain.getCreatedAt(),
            domain.getUpdatedAt()
        );
    }
}

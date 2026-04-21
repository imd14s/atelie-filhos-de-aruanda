package com.atelie.ecommerce.application.dto.marketing;

import java.time.LocalDateTime;
import java.util.UUID;

import com.atelie.ecommerce.domain.marketing.model.EmailQueue;

 
 
/**
 * DTO de resposta para itens da fila de e-mail.
 */
public record EmailQueueResponse(
    UUID id,
    String recipient,
    String subject,
    String content,
    String priority,
    String status,
    String type,
    LocalDateTime scheduledAt,
    LocalDateTime sentAt,
    LocalDateTime lastAttemptAt,
    Integer retryCount,
    String lastError,
    UUID campaignId,
    UUID signatureId
) {
    public static EmailQueueResponse fromDomain(EmailQueue domain) {
        if (domain == null) return null;
        return new EmailQueueResponse(
            domain.getId(),
            domain.getRecipient(),
            domain.getSubject(),
            domain.getContent(),
            domain.getPriority() != null ? domain.getPriority().name() : null,
            domain.getStatus() != null ? domain.getStatus().name() : null,
            domain.getType(),
            domain.getScheduledAt(),
            domain.getSentAt(),
            domain.getLastAttemptAt(),
            domain.getRetryCount(),
            domain.getLastError(),
            domain.getCampaignId(),
            domain.getSignatureId()
        );
    }
}

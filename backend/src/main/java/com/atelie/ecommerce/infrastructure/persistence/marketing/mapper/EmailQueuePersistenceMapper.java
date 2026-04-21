package com.atelie.ecommerce.infrastructure.persistence.marketing.mapper;

import java.util.List;
import java.util.stream.Collectors;

import com.atelie.ecommerce.domain.marketing.model.EmailQueue;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.EmailQueueEntity;
import org.springframework.stereotype.Component;

/**
 * Mapper para conversão entre o modelo de domínio EmailQueue e a entidade EmailQueueEntity.
 */
@Component
public class EmailQueuePersistenceMapper {

    public EmailQueue toDomain(EmailQueueEntity entity) {
        if (entity == null) return null;
        return EmailQueue.builder()
                .id(entity.getId())
                .recipient(entity.getRecipient())
                .subject(entity.getSubject())
                .content(entity.getContent())
                .priority(entity.getPriority())
                .status(entity.getStatus())
                .type(entity.getType())
                .scheduledAt(entity.getScheduledAt())
                .sentAt(entity.getSentAt())
                .lastAttemptAt(entity.getLastAttemptAt())
                .retryCount(entity.getRetryCount())
                .lastError(entity.getLastError())
                .campaignId(entity.getCampaignId())
                .signatureId(entity.getSignatureId())
                .build();
    }

    public EmailQueueEntity toEntity(EmailQueue domain) {
        if (domain == null) return null;
        return EmailQueueEntity.builder()
                .id(domain.getId())
                .recipient(domain.getRecipient())
                .subject(domain.getSubject())
                .content(domain.getContent())
                .priority(domain.getPriority())
                .status(domain.getStatus())
                .type(domain.getType())
                .scheduledAt(domain.getScheduledAt())
                .sentAt(domain.getSentAt())
                .lastAttemptAt(domain.getLastAttemptAt())
                .retryCount(domain.getRetryCount())
                .lastError(domain.getLastError())
                .campaignId(domain.getCampaignId())
                .signatureId(domain.getSignatureId())
                .build();
    }

    public List<EmailQueue> toDomainList(List<EmailQueueEntity> entities) {
        return entities.stream().map(this::toDomain).collect(Collectors.toList());
    }

    public List<EmailQueueEntity> toEntityList(List<EmailQueue> domains) {
        return domains.stream().map(this::toEntity).collect(Collectors.toList());
    }
}

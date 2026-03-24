package com.atelie.ecommerce.application.service.marketing;

import com.atelie.ecommerce.domain.marketing.model.EmailQueue;
import com.atelie.ecommerce.infrastructure.persistence.marketing.JpaEmailQueueRepository;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.EmailQueueEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class EmailQueueService {

    private final JpaEmailQueueRepository repository;

    @Transactional(readOnly = true)
    public List<EmailQueue> listAll() {
        return repository.findAll(Sort.by(Sort.Direction.DESC, "scheduledAt")).stream()
                .map(this::toDomain)
                .collect(Collectors.toList());
    }

    @Transactional
    public EmailQueue retry(UUID id) {
        return repository.findById(id).map(email -> {
            email.setStatus(EmailQueue.EmailStatus.PENDING);
            email.setRetryCount(0);
            email.setLastError(null);
            email.setScheduledAt(LocalDateTime.now());
            return toDomain(repository.save(email));
        }).orElse(null);
    }

    @Transactional
    public boolean delete(UUID id) {
        if (repository.existsById(id)) {
            repository.deleteById(id);
            return true;
        }
        return false;
    }

    @Transactional
    public void retryAllFailed() {
        List<EmailQueueEntity> failed = repository.findByStatus(EmailQueue.EmailStatus.FAILED);

        failed.forEach(email -> {
            email.setStatus(EmailQueue.EmailStatus.PENDING);
            email.setRetryCount(0);
            email.setLastError(null);
            email.setScheduledAt(LocalDateTime.now());
        });

        repository.saveAll(failed);
    }

    @Transactional
    public EmailQueue save(EmailQueue domain) {
        EmailQueueEntity entity = toEntity(domain);
        return toDomain(repository.save(entity));
    }

    @Transactional(readOnly = true)
    public List<EmailQueue> findByCampaignIdAndStatus(UUID campaignId, EmailQueue.EmailStatus status) {
        return repository.findByCampaignIdAndStatus(campaignId, status).stream()
                .map(this::toDomain)
                .collect(Collectors.toList());
    }

    @Transactional
    public void deleteAll(List<EmailQueue> emails) {
        List<EmailQueueEntity> entities = emails.stream()
                .map(this::toEntity)
                .collect(Collectors.toList());
        repository.deleteAll(entities);
    }

    @Transactional(readOnly = true)
    public long countByStatusAndSentAtAfter(EmailQueue.EmailStatus status, LocalDateTime startOfDay) {
        return repository.countByStatusAndSentAtAfter(status, startOfDay);
    }

    @Transactional(readOnly = true)
    public List<EmailQueue> findPendingEmails(LocalDateTime now, LocalDateTime retryThreshold) {
        return repository.findPendingEmails(now, retryThreshold).stream()
                .map(this::toDomain)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public long countByCampaignIdAndStatus(UUID campaignId, EmailQueue.EmailStatus status) {
        return repository.countByCampaignIdAndStatus(campaignId, status);
    }

    public EmailQueue toDomain(EmailQueueEntity entity) {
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
}

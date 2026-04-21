package com.atelie.ecommerce.application.service.marketing;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import com.atelie.ecommerce.domain.marketing.event.EmailCreatedEvent;
import com.atelie.ecommerce.domain.marketing.gateway.EmailQueueGateway;
import com.atelie.ecommerce.domain.marketing.model.EmailQueue;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service for managing the email queue.
 * Refactored to use EmailQueueGateway for Clean Architecture compliance.
 */
@Service
@RequiredArgsConstructor
public class EmailQueueService {

    private final EmailQueueGateway emailQueueGateway;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional(readOnly = true)
    public Page<EmailQueue> listAll(Pageable pageable) {
        return emailQueueGateway.findAll(pageable);
    }

    @Transactional
    public EmailQueue retry(UUID id) {
        return emailQueueGateway.findById(id).map(email -> {
            email.setStatus(EmailQueue.EmailStatus.PENDING);
            email.setRetryCount(0);
            email.setLastError(null);
            email.setScheduledAt(LocalDateTime.now());
            return emailQueueGateway.save(email);
        }).orElse(null);
    }

    @Transactional
    public boolean delete(UUID id) {
        if (emailQueueGateway.existsById(id)) {
            emailQueueGateway.deleteById(id);
            return true;
        }
        return false;
    }

    @Transactional
    public void retryAllFailed() {
        List<EmailQueue> failed = emailQueueGateway.findByStatus(EmailQueue.EmailStatus.FAILED);
        failed.forEach(email -> {
            email.setStatus(EmailQueue.EmailStatus.PENDING);
            email.setRetryCount(0);
            email.setLastError(null);
            email.setScheduledAt(LocalDateTime.now());
        });
        emailQueueGateway.saveAll(failed);
    }

    @Transactional
    public EmailQueue saveEmail(EmailQueue domain) {
        EmailQueue saved = emailQueueGateway.save(domain);
        eventPublisher.publishEvent(new EmailCreatedEvent(saved.getId(), saved.getPriority()));
        return saved;
    }

    @Transactional(readOnly = true)
    public List<EmailQueue> findByCampaignIdAndStatus(UUID campaignId, EmailQueue.EmailStatus status) {
        return emailQueueGateway.findByCampaignIdAndStatus(campaignId, status);
    }

    @Transactional
    public void deleteAll(List<EmailQueue> emails) {
        emailQueueGateway.deleteAll(emails);
    }

    @Transactional(readOnly = true)
    public long countByStatusAndSentAtAfter(EmailQueue.EmailStatus status, LocalDateTime startOfDay) {
        return emailQueueGateway.countByStatusAndSentAtAfter(status, startOfDay);
    }

    @Transactional(readOnly = true)
    public List<EmailQueue> findPendingEmails(LocalDateTime now, LocalDateTime retryThreshold) {
        return emailQueueGateway.findPendingEmails(now, retryThreshold);
    }

    @Transactional(readOnly = true)
    public long countByCampaignIdAndStatus(UUID campaignId, EmailQueue.EmailStatus status) {
        return emailQueueGateway.countByCampaignIdAndStatus(campaignId, status);
    }
}

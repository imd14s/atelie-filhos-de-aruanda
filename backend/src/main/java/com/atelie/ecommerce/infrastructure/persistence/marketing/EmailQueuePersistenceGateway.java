package com.atelie.ecommerce.infrastructure.persistence.marketing;


import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import com.atelie.ecommerce.domain.marketing.gateway.EmailQueueGateway;
import com.atelie.ecommerce.domain.marketing.model.EmailQueue;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.EmailQueueEntity;
import com.atelie.ecommerce.infrastructure.persistence.marketing.mapper.EmailQueuePersistenceMapper;
import lombok.RequiredArgsConstructor;
/**
 * Implementação do Gateway de EmailQueue utilizando JPA para persistência.
 */
@Component
@RequiredArgsConstructor
public class EmailQueuePersistenceGateway implements EmailQueueGateway {

    private final JpaEmailQueueRepository repository;
    private final EmailQueuePersistenceMapper mapper;

    @Override
    public EmailQueue save(EmailQueue emailQueue) {
        EmailQueueEntity entity = mapper.toEntity(emailQueue);
        return mapper.toDomain(repository.save(entity));
    }

    @Override
    public void saveAll(List<EmailQueue> emailQueues) {
        List<EmailQueueEntity> entities = mapper.toEntityList(emailQueues);
        repository.saveAll(entities);
    }

    @Override
    public Optional<EmailQueue> findById(UUID queueId) {
        return repository.findById(queueId).map(mapper::toDomain);
    }

    @Override
    public List<EmailQueue> findAll() {
        return repository.findAll(Sort.by(Sort.Direction.DESC, "scheduledAt")).stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public Page<EmailQueue> findAll(Pageable pageable) {
        return repository.findAll(pageable).map(mapper::toDomain);
    }

    @Override
    public List<EmailQueue> findByStatus(EmailQueue.EmailStatus status) {
        return repository.findByStatus(status).stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<EmailQueue> findByCampaignIdAndStatus(UUID campaignId, EmailQueue.EmailStatus status) {
        return repository.findByCampaignIdAndStatus(campaignId, status).stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<EmailQueue> findPendingEmails(LocalDateTime now, LocalDateTime retryThreshold) {
        return repository.findPendingEmails(now, retryThreshold).stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public long countByStatusAndSentAtAfter(EmailQueue.EmailStatus status, LocalDateTime startOfDay) {
        return repository.countByStatusAndSentAtAfter(status, startOfDay);
    }

    @Override
    public long countByCampaignIdAndStatus(UUID campaignId, EmailQueue.EmailStatus status) {
        return repository.countByCampaignIdAndStatus(campaignId, status);
    }

    @Override
    public long countByStatus(EmailQueue.EmailStatus status) {
        return repository.countByStatus(status);
    }

    @Override
    public void deleteById(UUID queueId) {
        repository.deleteById(queueId);
    }

    @Override
    public void deleteAll(List<EmailQueue> emailQueues) {
        repository.deleteAll(mapper.toEntityList(emailQueues));
    }

    @Override
    public boolean existsById(UUID queueId) {
        return repository.existsById(queueId);
    }

    @Override
    public boolean existsByRecipientAndSubject(String recipient, String subject) {
        return repository.existsByRecipientAndSubject(recipient, subject);
    }
}

package com.atelie.ecommerce.infrastructure.persistence.marketing;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.atelie.ecommerce.domain.marketing.model.EmailQueue;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.EmailQueueEntity;

@Repository
public interface JpaEmailQueueRepository extends JpaRepository<EmailQueueEntity, UUID> {

    @Query("SELECT e FROM EmailQueueEntity e WHERE e.status = 'PENDING' AND e.scheduledAt <= :currentTime "
            + "AND (e.lastAttemptAt IS NULL OR e.lastAttemptAt <= :retryThreshold) "
            + "ORDER BY e.priority DESC, e.scheduledAt ASC")
    List<EmailQueueEntity> findPendingEmails(LocalDateTime currentTime, LocalDateTime retryThreshold);

    long countByStatusAndSentAtAfter(EmailQueue.EmailStatus status, LocalDateTime startOfDay);

    long countByCampaignIdAndStatus(UUID campaignId, EmailQueue.EmailStatus status);

    List<EmailQueueEntity> findByCampaignIdAndStatus(UUID campaignId, EmailQueue.EmailStatus status);

    boolean existsByRecipientAndTypeAndStatus(String recipient, String type, EmailQueue.EmailStatus status);

    boolean existsByRecipientAndSubject(String recipient, String subject);

    List<EmailQueueEntity> findByStatus(EmailQueue.EmailStatus status);

    long countByStatus(EmailQueue.EmailStatus status);

    @Modifying
    @Query("UPDATE EmailQueueEntity e SET e.signatureId = NULL WHERE e.signatureId = :signatureId")
    int clearSignatureId(UUID signatureId);
}

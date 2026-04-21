package com.atelie.ecommerce.domain.marketing.gateway;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.atelie.ecommerce.domain.marketing.model.EmailQueue;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Interface de gateway para persistência de filas de e-mail.
 * Define operações de domínio sem expor detalhes de JPA.
 */
public interface EmailQueueGateway {
    
    EmailQueue save(EmailQueue emailQueue);
    
    void saveAll(List<EmailQueue> emailQueues);
    
    Optional<EmailQueue> findById(UUID id);
    
    List<EmailQueue> findAll();
    
    Page<EmailQueue> findAll(Pageable pageable);
    
    List<EmailQueue> findByStatus(EmailQueue.EmailStatus status);
    
    List<EmailQueue> findByCampaignIdAndStatus(UUID campaignId, EmailQueue.EmailStatus status);
    
    List<EmailQueue> findPendingEmails(LocalDateTime now, LocalDateTime retryThreshold);
    
    long countByStatusAndSentAtAfter(EmailQueue.EmailStatus status, LocalDateTime startOfDay);
    
    long countByCampaignIdAndStatus(UUID campaignId, EmailQueue.EmailStatus status);
    
    long countByStatus(EmailQueue.EmailStatus status);
    
    void deleteById(UUID id);
    
    void deleteAll(List<EmailQueue> emailQueues);
    
    boolean existsById(UUID id);
    
    boolean existsByRecipientAndSubject(String recipient, String subject);
}

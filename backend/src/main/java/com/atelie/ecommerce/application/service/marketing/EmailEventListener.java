package com.atelie.ecommerce.application.service.marketing;

import com.atelie.ecommerce.domain.marketing.event.EmailCreatedEvent;
import com.atelie.ecommerce.domain.marketing.gateway.EmailQueueGateway;
import com.atelie.ecommerce.domain.marketing.model.EmailQueue;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.Instant;
import java.time.LocalDateTime;

/**
 * Listener for EmailCreatedEvent.
 * Implements the Push (Event-Driven) logic for email delivery.
 * 
 * Uses TransactionalEventListener to ensure the DB record is persisted
 * before attempting delivery in an async thread.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class EmailEventListener {

    private final EmailQueueGateway emailQueueGateway;
    private final EmailService emailService;
    private final EmailCampaignService campaignService;
    private final TaskScheduler taskScheduler;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onEmailCreated(EmailCreatedEvent event) {
        processDelivery(event.emailId());
    }

    /**
     * Internal method to handle the delivery logic.
     * Can be called by the event listener or scheduled retries.
     */
    public void processDelivery(java.util.UUID emailId) {
        log.debug("Processing delivery for email: {}", emailId);
        
        emailQueueGateway.findById(emailId).ifPresent(email -> {
            if (email.getStatus() == EmailQueue.EmailStatus.SENT || 
                email.getStatus() == EmailQueue.EmailStatus.FAILED) {
                return;
            }

            try {
                email.setLastAttemptAt(LocalDateTime.now());
                emailService.sendEmail(email);
                
                email.setStatus(EmailQueue.EmailStatus.SENT);
                email.setSentAt(LocalDateTime.now());
                
                if (email.getCampaignId() != null) {
                    campaignService.updateCampaignProgress(email.getCampaignId());
                }
                
                emailQueueGateway.save(email);
                log.info("Email {} sent successfully to {}", emailId, email.getRecipient());

            } catch (Exception e) {
                handleFailure(email, e.getMessage());
            }
        });
    }

    private void handleFailure(EmailQueue email, String errorMessage) {
        log.error("Failed to send email {}: {}", email.getId(), errorMessage);
        
        email.setRetryCount(email.getRetryCount() + 1);
        email.setLastError(errorMessage);
        
        if (email.getRetryCount() >= 3) {
            email.setStatus(EmailQueue.EmailStatus.FAILED);
            emailQueueGateway.save(email);
        } else {
            email.setStatus(EmailQueue.EmailStatus.PENDING);
            emailQueueGateway.save(email);

            // Schedule a retry using TaskScheduler (Zero Polling)
            // Incremental delay: 5min, 15min, etc.
            long delaySeconds = email.getRetryCount() * 300L; 
            log.info("Scheduling retry for email {} in {} seconds", email.getId(), delaySeconds);
            
            taskScheduler.schedule(() -> processDelivery(email.getId()), 
                                    Instant.now().plusSeconds(delaySeconds));
        }
    }
}

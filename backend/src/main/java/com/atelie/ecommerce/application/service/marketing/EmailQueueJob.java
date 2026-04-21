package com.atelie.ecommerce.application.service.marketing;

import com.atelie.ecommerce.domain.marketing.model.EmailQueue;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Job responsible for recovering emails in the queue.
 * In a Zero-Polling architecture, this component is no longer a periodic scheduler.
 * It acts as a safety net that runs ONLY ONCE at startup to pick up pending emails.
 */
@Service
public class EmailQueueJob {

    private static final Logger log = LoggerFactory.getLogger(EmailQueueJob.class);

    private final EmailQueueService emailQueueService;
    private final EmailEventListener emailEventListener;

    public EmailQueueJob(EmailQueueService emailQueueService, EmailEventListener emailEventListener) {
        this.emailQueueService = emailQueueService;
        this.emailEventListener = emailEventListener;
    }

    /**
     * Recovery Sweep (Startup Only).
     * Eliminates persistent polling while maintaining resilience.
     */
    @EventListener(ApplicationReadyEvent.class)
    public void startupRecoverySweep() {
        log.info("Starting Zero-Polling Recovery Sweep (Startup Phase)...");
        
        // Find everything that is PENDING or was being processed when the server stopped
        // We consider anything scheduled until now or that should have been retried
        LocalDateTime currentTime = LocalDateTime.now();
        LocalDateTime retryThreshold = currentTime.minusMinutes(5);
        
        List<EmailQueue> pendingEmails = emailQueueService.findPendingEmails(currentTime, retryThreshold);
        
        if (pendingEmails.isEmpty()) {
            log.info("No pending emails found during recovery sweep.");
            return;
        }

        log.info("Found {} pending emails to recover. Re-scheduling deliveries...", pendingEmails.size());
        
        for (EmailQueue email : pendingEmails) {
            // Re-schedule delivery via the reactive listener logic
            emailEventListener.processDelivery(email.getId());
        }
        
        log.info("Recovery sweep completed.");
    }

    /**
     * @deprecated Polling is eliminated in favor of Event-Driven Push.
     */
    @Deprecated
    public void processQueue() {
        // Method kept only for transition/reference if needed by tests, but no longer @Scheduled
    }

}

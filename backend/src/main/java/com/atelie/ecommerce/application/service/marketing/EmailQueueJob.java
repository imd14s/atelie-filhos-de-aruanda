package com.atelie.ecommerce.application.service.marketing;

import com.atelie.ecommerce.domain.marketing.model.EmailQueue;
import com.atelie.ecommerce.domain.marketing.model.EmailCampaign;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class EmailQueueJob {

    private static final Logger log = LoggerFactory.getLogger(EmailQueueJob.class);
    private static final int DAILY_LIMIT = 450;
    private static final int BATCH_SIZE = 20;

    private final EmailQueueService emailQueueService;
    private final EmailService emailService;
    private final EmailCampaignService campaignService;
    
    private final long emailDelayMillis;

    public EmailQueueJob(EmailQueueService emailQueueService, 
            EmailService emailService,
            EmailCampaignService campaignService,
            @Value("${email.queue.delay-ms:2000}") long emailDelayMillis) {
        this.emailQueueService = emailQueueService;
        this.emailService = emailService;
        this.campaignService = campaignService;
        this.emailDelayMillis = emailDelayMillis;
    }

    @Scheduled(fixedDelay = 60000)
    @Transactional
    public void processQueue() {
        log.debug("[DEBUG-NEWSLETTER] EmailQueueJob.processQueue() executado em {}", LocalDateTime.now());

        LocalDateTime today = LocalDateTime.now().withHour(0).withMinute(0).withSecond(0).withNano(0);
        long sentToday = emailQueueService.countByStatusAndSentAtAfter(EmailQueue.EmailStatus.SENT, today);

        if (sentToday >= DAILY_LIMIT) {
            log.warn("Daily email limit reached ({}/{}). Skipping queue processing.", sentToday, DAILY_LIMIT);
            return;
        }

        int remainingQuota = DAILY_LIMIT - (int) sentToday;
        int limit = Math.min(BATCH_SIZE, remainingQuota);

        LocalDateTime retryThreshold = LocalDateTime.now().minusMinutes(5);
        List<EmailQueue> pendingEmails = emailQueueService.findPendingEmails(LocalDateTime.now(), retryThreshold);

        if (pendingEmails.isEmpty()) {
            return;
        }

        int count = Math.min(pendingEmails.size(), limit);
        log.info("Processing {} emails from queue. Daily quota used: {}/{}", count, sentToday, DAILY_LIMIT);

        for (int i = 0; i < count; i++) {
            EmailQueue email = pendingEmails.get(i);
            try {
                email.setLastAttemptAt(LocalDateTime.now());
                emailService.sendEmail(email);
                email.setStatus(EmailQueue.EmailStatus.SENT);
                email.setSentAt(LocalDateTime.now());

                if (email.getCampaignId() != null) {
                    campaignService.updateCampaignProgress(email.getCampaignId());
                }
            } catch (Exception e) {
                log.error("Failed to send email to {}: {}", email.getRecipient(), e.getMessage());
                email.setRetryCount(email.getRetryCount() + 1);
                email.setLastError(e.getMessage());
                if (email.getRetryCount() >= 3) {
                    email.setStatus(EmailQueue.EmailStatus.FAILED);
                }
            }
            emailQueueService.save(email);

            if (email.getPriority() != EmailQueue.EmailPriority.HIGH && emailDelayMillis > 0) {
                try {
                    Thread.sleep(emailDelayMillis);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
    }

}

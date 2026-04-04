package com.atelie.ecommerce.application.service.common;

import com.atelie.ecommerce.domain.auth.gateway.UserGateway;
import com.atelie.ecommerce.domain.auth.model.User;
import com.atelie.ecommerce.domain.marketing.gateway.NewsletterGateway;
import com.atelie.ecommerce.domain.marketing.model.NewsletterSubscriber;
import com.atelie.ecommerce.application.service.config.DynamicConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Job for routine maintenance and cleanup.
 * Refactored to use Domain Gateways for Clean Architecture compliance.
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class CleanupJob {

    private final UserGateway userGateway;
    private final NewsletterGateway newsletterGateway;
    private final DynamicConfigService configService;

    /**
     * Run every hour to cleanup unverified accounts and subscribers.
     */
    @Scheduled(cron = "0 0 * * * *")
    @Transactional
    public void cleanupUnverified() {
        String waitTime = configService.get("SECURITY_UNVERIFIED_WAIT_TIME", "24h");
        int hours;
        switch (waitTime) {
            case "48h":
                hours = 48;
                break;
            case "7d":
                hours = 24 * 7;
                break;
            case "24h":
            default:
                hours = 24;
                break;
        }

        LocalDateTime cutoff = LocalDateTime.now().minusHours(hours);
        log.info("Starting cleanup for records created before {} (Wait time: {})", cutoff, waitTime);

        // Cleanup unverified users
        long deletedUsers = userGateway.findAll().stream()
                .filter(u -> !Boolean.TRUE.equals(u.getEmailVerified()) && u.getCreatedAt().isBefore(cutoff))
                .peek(userGateway::delete)
                .count();

        // Cleanup unverified newsletter subscribers
        long deletedSubscribers = newsletterGateway.findAll(org.springframework.data.domain.Pageable.unpaged()).getContent().stream()
                .filter(s -> !Boolean.TRUE.equals(s.getEmailVerified()) && s.getSubscribedAt().isBefore(cutoff))
                .peek(s -> newsletterGateway.deleteById(s.getId()))
                .count();

        if (deletedUsers > 0 || deletedSubscribers > 0) {
            log.info("Cleanup completed: Deleted {} unverified users and {} unverified subscribers.",
                    deletedUsers, deletedSubscribers);
        }
    }
}

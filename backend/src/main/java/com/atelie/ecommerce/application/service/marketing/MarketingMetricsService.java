package com.atelie.ecommerce.application.service.marketing;

import com.atelie.ecommerce.domain.auth.gateway.UserGateway;
import com.atelie.ecommerce.domain.marketing.gateway.NewsletterGateway;
import com.atelie.ecommerce.domain.marketing.model.EmailQueue;
import com.atelie.ecommerce.infrastructure.persistence.marketing.JpaEmailQueueRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * Service to aggregate marketing metrics from various domains.
 * Refactored to use Domain Gateways for Clean Architecture compliance.
 */
@Service
@RequiredArgsConstructor
public class MarketingMetricsService {

    private final UserGateway userGateway;
    private final NewsletterGateway newsletterGateway;
    private final JpaEmailQueueRepository emailQueueRepository; // TODO: Refactor once EmailQueue gateway is ready

    /**
     * Retrieves a map of marketing metrics.
     * @return Map containing metric names and values.
     */
    public Map<String, Long> getMetrics() {
        long totalCustomers = userGateway.countByRole("CUSTOMER");
        long totalNewsletter = newsletterGateway.count();
        long totalRegistrations = totalCustomers + totalNewsletter;

        long verifiedCustomers = userGateway.countByRoleAndEmailVerifiedTrue("CUSTOMER");
        long verifiedNewsletter = newsletterGateway.countByEmailVerifiedTrue();
        long totalVerified = verifiedCustomers + verifiedNewsletter;

        long totalSent = emailQueueRepository.countByStatus(EmailQueue.EmailStatus.SENT);

        return Map.of(
                "totalRegistrations", totalRegistrations,
                "verifiedUsers", totalVerified,
                "emailsSent", totalSent,
                "totalNewsletter", totalNewsletter);
    }
}

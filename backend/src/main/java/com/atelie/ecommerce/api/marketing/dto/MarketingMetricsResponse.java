package com.atelie.ecommerce.api.marketing.dto;

import lombok.Builder;
import lombok.Getter;

/**
 * DTO para as métricas consolidadas de marketing.
 * Padronizado em CamelCase para integração profissional com o dashboard.
 */
@Getter
@Builder
public class MarketingMetricsResponse {
    private final long totalRegistrations;
    private final long verifiedUsers;
    private final long emailsSent;
    private final long totalNewsletterSubscribers;
}

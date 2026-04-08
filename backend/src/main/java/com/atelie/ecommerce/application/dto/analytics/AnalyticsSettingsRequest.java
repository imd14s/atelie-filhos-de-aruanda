package com.atelie.ecommerce.application.dto.analytics;

import jakarta.validation.constraints.NotNull;

/**
 * DTO para atualização das configurações de Analytics (GA4, Ads).
 */
public record AnalyticsSettingsRequest(
    @NotNull(message = "O campo ga4Enabled é obrigatório")
    boolean ga4Enabled,

    String ga4MeasurementId,

    @NotNull(message = "O campo adsEnabled é obrigatório")
    boolean adsEnabled,

    String adsConversionId
) {}

package com.atelie.ecommerce.application.dto.analytics;

import com.atelie.ecommerce.domain.analytics.model.AnalyticsSettings;

public record AnalyticsSettingsResponse(
    boolean ga4Enabled,
    String ga4MeasurementId,
    boolean adsEnabled,
    String adsConversionId
) {
    public static AnalyticsSettingsResponse fromDomain(AnalyticsSettings domain) {
        return new AnalyticsSettingsResponse(
            domain.isGa4Enabled(),
            domain.getGa4MeasurementId(),
            domain.isAdsEnabled(),
            domain.getAdsConversionId()
        );
    }
}

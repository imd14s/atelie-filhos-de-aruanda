package com.atelie.ecommerce.application.service.config.dto;

import java.util.List;

import com.atelie.ecommerce.domain.config.SystemConfig;

public record AnalyticsConfigResponse(
        boolean ga4Enabled,
        String ga4MeasurementId,
        boolean adsEnabled,
        String adsConversionId
) {
    public static AnalyticsConfigResponse fromDomain(List<SystemConfig> configs) {
        boolean ga4Enabled = configs.stream()
                .filter(c -> "GA4_ENABLED".equals(c.key()))
                .map(c -> Boolean.parseBoolean(c.value()))
                .findFirst()
                .orElse(false);

        String ga4MeasurementId = configs.stream()
                .filter(c -> "GA4_MEASUREMENT_ID".equals(c.key()))
                .map(SystemConfig::value)
                .findFirst()
                .orElse(null);

        boolean adsEnabled = configs.stream()
                .filter(c -> "ADS_ENABLED".equals(c.key()))
                .map(c -> Boolean.parseBoolean(c.value()))
                .findFirst()
                .orElse(false);

        String adsConversionId = configs.stream()
                .filter(c -> "ADS_CONVERSION_ID".equals(c.key()))
                .map(SystemConfig::value)
                .findFirst()
                .orElse(null);

        return new AnalyticsConfigResponse(ga4Enabled, ga4MeasurementId, adsEnabled, adsConversionId);
    }
}

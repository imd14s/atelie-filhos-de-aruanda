package com.atelie.ecommerce.application.service.config.dto;

import java.util.List;

import com.atelie.ecommerce.domain.config.SystemConfig;

public record AnalyticsConfigResponse(boolean ga4Enabled, String ga4MeasurementId, boolean adsEnabled,
		String adsConversionId) {
  public static AnalyticsConfigResponse fromDomain(List<SystemConfig> configs) {
    boolean ga4Enabled = configs.stream().filter(config -> "GA4_ENABLED".equals(config.configKey()))
        .map(config -> Boolean.parseBoolean(config.value())).findFirst().orElse(false);

    String ga4MeasurementId = configs.stream().filter(config -> "GA4_MEASUREMENT_ID".equals(config.configKey()))
        .map(SystemConfig::value).findFirst().orElse(null);

    boolean adsEnabled = configs.stream().filter(config -> "ADS_ENABLED".equals(config.configKey()))
        .map(config -> Boolean.parseBoolean(config.value())).findFirst().orElse(false);

    String adsConversionId = configs.stream().filter(config -> "ADS_CONVERSION_ID".equals(config.configKey()))
        .map(SystemConfig::value).findFirst().orElse(null);

		return new AnalyticsConfigResponse(ga4Enabled, ga4MeasurementId, adsEnabled, adsConversionId);
	}
}

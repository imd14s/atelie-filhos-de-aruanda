package com.atelie.ecommerce.api.config.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Data Transfer Object for public Analytics configuration.
 * Contains purely public tracking IDs for frontend use.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record AnalyticsConfigResponse(
    boolean ga4Enabled,
    String ga4MeasurementId,
    boolean adsEnabled,
    String adsConversionId
) {
}

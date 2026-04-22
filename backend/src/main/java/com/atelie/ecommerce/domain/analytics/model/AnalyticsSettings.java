package com.atelie.ecommerce.domain.analytics.model;


import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AnalyticsSettings {
    private boolean ga4Enabled;
    private String ga4MeasurementId;
    
    private boolean adsEnabled;
    private String adsConversionId;
}

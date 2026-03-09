package com.atelie.ecommerce.api.settings;

import com.atelie.ecommerce.application.service.config.SystemConfigService;
import com.atelie.ecommerce.domain.analytics.model.AnalyticsSettings;
import com.atelie.ecommerce.domain.common.event.EntityChangedEvent;
import com.atelie.ecommerce.domain.config.SystemConfig;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/settings/analytics")
@PreAuthorize("hasRole('ADMIN')")
public class AnalyticsSettingsController {

    private final SystemConfigService configService;
    private final ApplicationEventPublisher eventPublisher;

    public AnalyticsSettingsController(SystemConfigService configService, ApplicationEventPublisher eventPublisher) {
        this.configService = configService;
        this.eventPublisher = eventPublisher;
    }

    @GetMapping
    public ResponseEntity<AnalyticsSettings> getSettings() {
        List<SystemConfig> allConfigs = configService.listAll();
        // Converte lista em mapa para facilitar buscas
        Map<String, String> configMap = allConfigs.stream()
                .filter(c -> c.key().startsWith("ANALYTICS_"))
                .collect(Collectors.toMap(SystemConfig::key, SystemConfig::value));

        AnalyticsSettings settings = AnalyticsSettings.builder()
                .ga4Enabled(Boolean.parseBoolean(configMap.getOrDefault("ANALYTICS_GA4_ENABLED", "false")))
                .ga4MeasurementId(configMap.getOrDefault("ANALYTICS_GA4_MEASUREMENT_ID", ""))
                .adsEnabled(Boolean.parseBoolean(configMap.getOrDefault("ANALYTICS_ADS_ENABLED", "false")))
                .adsConversionId(configMap.getOrDefault("ANALYTICS_ADS_CONVERSION_ID", ""))
                .build();

        return ResponseEntity.ok(settings);
    }

    @PostMapping
    public ResponseEntity<Void> updateSettings(@RequestBody AnalyticsSettings request) {
        configService.upsert("ANALYTICS_GA4_ENABLED", String.valueOf(request.isGa4Enabled()));
        configService.upsert("ANALYTICS_GA4_MEASUREMENT_ID", request.getGa4MeasurementId() != null ? request.getGa4MeasurementId() : "");
        
        configService.upsert("ANALYTICS_ADS_ENABLED", String.valueOf(request.isAdsEnabled()));
        configService.upsert("ANALYTICS_ADS_CONVERSION_ID", request.getAdsConversionId() != null ? request.getAdsConversionId() : "");

        eventPublisher.publishEvent(new EntityChangedEvent(this, "SYSTEM_CONFIG"));
        return ResponseEntity.noContent().build();
    }
}

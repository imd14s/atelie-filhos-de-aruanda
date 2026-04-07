package com.atelie.ecommerce.application.service.config;

import com.atelie.ecommerce.application.service.config.dto.AnalyticsConfigResponse;
import com.atelie.ecommerce.application.service.config.dto.MercadoPagoConfigResponse;
import com.atelie.ecommerce.domain.config.SystemConfig;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PublicConfigService {

    private final SystemConfigService systemConfigService;
    private final ObjectMapper objectMapper;

    @Value("${app.mercadopago.mode:sandbox}")
    private String mode;

    @Value("${app.mercadopago.sandbox.public-key:}")
    private String sandboxPublicKey;

    @Value("${app.mercadopago.production.public-key:}")
    private String productionPublicKey;

    public PublicConfigService(SystemConfigService systemConfigService,
                               ObjectMapper objectMapper) {
        this.systemConfigService = systemConfigService;
        this.objectMapper = objectMapper;
    }

    public AnalyticsConfigResponse getAnalyticsConfig() {
        // Fonte da Verdade (DDT): Usar o método renomeado para evitar colisões
        List<SystemConfig> allConfigs = systemConfigService.getAllCurrentSystemConfigsAsList();

        boolean ga4Enabled = allConfigs.stream()
                .filter(c -> "GA4_ENABLED".equals(c.key()))
                .map(c -> Boolean.parseBoolean(c.value()))
                .findFirst()
                .orElse(false);

        String ga4MeasurementId = allConfigs.stream()
                .filter(c -> "GA4_MEASUREMENT_ID".equals(c.key()))
                .map(SystemConfig::value)
                .findFirst()
                .orElse(null);

        boolean adsEnabled = allConfigs.stream()
                .filter(c -> "ADS_ENABLED".equals(c.key()))
                .map(c -> Boolean.parseBoolean(c.value()))
                .findFirst()
                .orElse(false);

        String adsConversionId = allConfigs.stream()
                .filter(c -> "ADS_CONVERSION_ID".equals(c.key()))
                .map(SystemConfig::value)
                .findFirst()
                .orElse(null);

        return new AnalyticsConfigResponse(
                ga4Enabled,
                ga4MeasurementId,
                adsEnabled,
                adsConversionId
        );
    }

    public MercadoPagoConfigResponse getMercadoPagoPublicKey() {
        String activePublicKey = "sandbox".equalsIgnoreCase(mode) 
            ? sandboxPublicKey 
            : productionPublicKey;
        
        boolean disabled = (activePublicKey == null || activePublicKey.isBlank());
        return new MercadoPagoConfigResponse(disabled, disabled ? null : activePublicKey);
    }
}

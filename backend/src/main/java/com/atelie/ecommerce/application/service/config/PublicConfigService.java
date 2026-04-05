package com.atelie.ecommerce.application.service.config;

import com.atelie.ecommerce.application.service.config.dto.AnalyticsConfigResponse;
import com.atelie.ecommerce.application.service.config.dto.MercadoPagoConfigResponse;
import com.atelie.ecommerce.domain.config.SystemConfig;
import com.atelie.ecommerce.domain.service.port.ServiceProviderConfigGateway;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PublicConfigService {

    private final ServiceProviderConfigGateway configGateway;
    private final SystemConfigService systemConfigService;
    private final ObjectMapper objectMapper;

    public PublicConfigService(ServiceProviderConfigGateway configGateway,
                               SystemConfigService systemConfigService,
                               ObjectMapper objectMapper) {
        this.configGateway = configGateway;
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
        return configGateway.findConfigJson("mercadopago", "production")
                .map(json -> {
                    try {
                        JsonNode node = objectMapper.readTree(json);
                        boolean disabled = node.has("disabled") && node.get("disabled").asBoolean();
                        String publicKey = node.has("public_key") ? node.get("public_key").asText() : null;
                        return new MercadoPagoConfigResponse(disabled, publicKey);
                    } catch (Exception e) {
                        return new MercadoPagoConfigResponse(true, null);
                    }
                })
                .orElse(new MercadoPagoConfigResponse(true, null));
    }
}

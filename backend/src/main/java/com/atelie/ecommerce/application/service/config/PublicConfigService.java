package com.atelie.ecommerce.application.service.config;

import com.atelie.ecommerce.api.config.dto.AnalyticsConfigResponse;
import com.atelie.ecommerce.api.config.dto.MercadoPagoConfigResponse;
import com.atelie.ecommerce.domain.config.SystemConfig;
import com.atelie.ecommerce.domain.service.port.ServiceProviderConfigGateway;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Service to manage and retrieve public configuration for front-end consumption.
 * Encapsulates logic for parsing provider-specific configurations and system metrics.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PublicConfigService {

    private final ServiceProviderConfigGateway configGateway;
    private final ObjectMapper objectMapper;
    private final SystemConfigService systemConfigService;

    /**
     * Extracts and validates public Mercado Pago configuration from provider JSON.
     * 
     * @return MercadoPagoConfigResponse containing public-facing keys or failure reasons.
     */
    public MercadoPagoConfigResponse getMercadoPagoPublicKey() {
        log.debug("Initializing search for public Mercado Pago configuration");
        
        return configGateway.findConfigJson("MERCADO_PAGO", "PRODUCTION")
                .map(this::parseMpConfig)
                .orElseGet(() -> {
                    log.warn("[PUBLIC-CONFIG] Mercado Pago PRODUCTION config not found in DB.");
                    return MercadoPagoConfigResponse.disabled("CONFIG_MISSING", "Payment configuration not yet performed.");
                });
    }

    private MercadoPagoConfigResponse parseMpConfig(String json) {
        try {
            JsonNode root = objectMapper.readTree(json);
            String mode = root.path("mode").asText("production").toLowerCase();
            
            JsonNode credentialsBase = "sandbox".equals(mode) ? root.path("test_credentials") : root.path("production_credentials");
            
            // Legacy fallback
            if (credentialsBase.isMissingNode() || credentialsBase.path("publicKey").isMissingNode() || credentialsBase.path("publicKey").asText().isBlank()) {
                credentialsBase = root.path("credentials");
            }
            
            String publicKey = credentialsBase.path("publicKey").asText();
            if (publicKey == null || publicKey.isBlank()) {
                log.warn("[PUBLIC-CONFIG] Public Key found is empty or null in JSON.");
                return MercadoPagoConfigResponse.disabled("PUBLIC_KEY_EMPTY", "Public Key is empty.");
            }

            boolean pixActive = false;
            double pixDiscountPercent = 0;
            int maxInstallments = 12;
            int interestFree = 1;
            boolean cardActive = false;
            boolean boletoActive = false;

            JsonNode methodsNode = root.path("methods").path("enabled");
            if (!methodsNode.isMissingNode()) {
                JsonNode pixNode = methodsNode.path("pix");
                if (!pixNode.isMissingNode()) {
                    pixActive = pixNode.path("active").asBoolean(false);
                    pixDiscountPercent = pixNode.path("discountPercent").asDouble(0);
                }

                JsonNode cardNode = methodsNode.path("card");
                if (!cardNode.isMissingNode()) {
                    cardActive = cardNode.path("active").asBoolean(false);
                    maxInstallments = cardNode.path("maxInstallments").asInt(12);
                    interestFree = cardNode.path("interestFree").asInt(1);
                }

                boletoActive = methodsNode.path("boleto").path("active").asBoolean(false);
            }

            return MercadoPagoConfigResponse.of(publicKey, pixActive, pixDiscountPercent, cardActive, maxInstallments, interestFree, boletoActive);
        } catch (Exception e) {
            log.error("[PUBLIC-CONFIG] Error processing MP configuration JSON: {}", e.getMessage(), e);
            return MercadoPagoConfigResponse.disabled("PARSE_ERROR", "Error parsing configuration.");
        }
    }

    /**
     * Retrieves public analytics settings from system configurations.
     * 
     * @return AnalyticsConfigResponse with public tracking IDs.
     */
    public AnalyticsConfigResponse getAnalyticsConfig() {
        log.debug("Fetching public analytics configuration");
        
        List<SystemConfig> allConfigs = systemConfigService.listAll();
        Map<String, String> configMap = allConfigs.stream()
                .filter(c -> c.key().startsWith("ANALYTICS_"))
                .collect(Collectors.toMap(SystemConfig::key, SystemConfig::value));
                
        boolean ga4Enabled = Boolean.parseBoolean(configMap.getOrDefault("ANALYTICS_GA4_ENABLED", "false"));
        String ga4MeasurementId = configMap.getOrDefault("ANALYTICS_GA4_MEASUREMENT_ID", "");
        
        boolean adsEnabled = Boolean.parseBoolean(configMap.getOrDefault("ANALYTICS_ADS_ENABLED", "false"));
        String adsConversionId = configMap.getOrDefault("ANALYTICS_ADS_CONVERSION_ID", "");
        
        return new AnalyticsConfigResponse(
            ga4Enabled,
            ga4Enabled ? ga4MeasurementId : null,
            adsEnabled,
            adsEnabled ? adsConversionId : null
        );
    }
}

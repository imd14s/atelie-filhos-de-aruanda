package com.atelie.ecommerce.api.config;

import com.atelie.ecommerce.domain.service.port.ServiceProviderConfigGateway;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.atelie.ecommerce.application.service.config.SystemConfigService;
import com.atelie.ecommerce.domain.config.SystemConfig;
import com.atelie.ecommerce.application.service.payment.PaymentService;
import com.atelie.ecommerce.api.serviceengine.ServiceResult;
import org.springframework.web.bind.annotation.RequestParam;
import java.math.BigDecimal;

@RestController
@RequestMapping("/api/config/public")
public class PublicConfigController {

    private static final Logger log = LoggerFactory.getLogger(PublicConfigController.class);

    private final ServiceProviderConfigGateway configGateway;
    private final ObjectMapper objectMapper;
    private final SystemConfigService systemConfigService;
    private final PaymentService paymentService;

    public PublicConfigController(ServiceProviderConfigGateway configGateway, ObjectMapper objectMapper, SystemConfigService systemConfigService, PaymentService paymentService) {
        this.configGateway = configGateway;
        this.objectMapper = objectMapper;
        this.systemConfigService = systemConfigService;
        this.paymentService = paymentService;
    }

    @GetMapping("/mercado-pago/public-key")
    public ResponseEntity<Map<String, Object>> getMercadoPagoPublicKey() {
        log.info("[DEBUG] Iniciando busca da chave pública do Mercado Pago");
        return configGateway.findConfigJson("MERCADO_PAGO", "PRODUCTION")
                .map(json -> {
                    try {
                        log.debug("[DEBUG] JSON bruto recuperado: {}", json);
                        JsonNode root = objectMapper.readTree(json);
                        
                        // 1. Detecta o modo (sandbox ou production) do toggle do Dashboard
                        String mode = root.path("mode").asText("production").toLowerCase();
                        
                        // 2. Seleciona as credenciais baseadas no ambiente
                        JsonNode credentialsBase;
                        if ("sandbox".equals(mode)) {
                            credentialsBase = root.path("test_credentials");
                        } else {
                            credentialsBase = root.path("production_credentials");
                        }
                        
                        // 3. Fallback para chaves legado se as novas pastas estiverem vazias
                        if (credentialsBase.isMissingNode() || credentialsBase.path("publicKey").isMissingNode() || credentialsBase.path("publicKey").asText().isBlank()) {
                            credentialsBase = root.path("credentials");
                        }
                        
                        String publicKey = credentialsBase.path("publicKey").asText();
                        log.info("[MP-PUBLIC-CONFIG] Modo: {}. Public Key: {}...", mode.toUpperCase(), (publicKey != null && publicKey.length() > 10 ? publicKey.substring(0, 10) : "VAZIA"));

                        if (publicKey == null || publicKey.isBlank()) {
                            log.warn("[DEBUG] Chave pública encontrada está vazia ou nula no JSON");
                            Map<String, Object> empty = new HashMap<>();
                            empty.put("enabled", false);
                            empty.put("reason", "PUBLIC_KEY_EMPTY");
                            return ResponseEntity.ok(empty);
                        }

                        boolean pixActive = false;
                        double pixDiscountPercent = 0;
                        boolean cardActive = false;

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
                            }
                        }

                        Map<String, Object> responseConfig = new HashMap<>();
                        responseConfig.put("publicKey", publicKey);
                        responseConfig.put("pixActive", pixActive);
                        responseConfig.put("pixDiscountPercent", pixDiscountPercent);
                        responseConfig.put("cardActive", cardActive);

                        return ResponseEntity.ok(responseConfig);
                    } catch (Exception e) {
                        log.error("[DEBUG] Erro catastrófico ao processar JSON: {}", e.getMessage(), e);
                        return ResponseEntity.internalServerError().<Map<String, Object>>build();
                    }
                })
                .orElseGet(() -> {
                    log.warn(
                            "[DEBUG] Configuração MERCADO_PAGO/PRODUCTION não encontrada no banco. O administrador ainda não configurou as chaves.");
                    Map<String, Object> fallback = new HashMap<>();
                    fallback.put("enabled", false);
                    fallback.put("reason", "CONFIG_MISSING");
                    fallback.put("message", "A configuração de pagamento ainda não foi realizada pelo administrador.");
                    return ResponseEntity.ok(fallback);
                });
    }

    @GetMapping("/mercado-pago/installments")
    public ResponseEntity<Object> getInstallments(
            @RequestParam BigDecimal amount,
            @RequestParam(required = false) String bin,
            @RequestParam(required = false) String paymentMethodId
    ) {
        log.info("[PUBLIC-CONFIG] Buscando parcelamento dinâmico para valor: {} (BIN: {}, PM: {})", amount, bin, paymentMethodId);
        ServiceResult result = paymentService.getInstallments(amount, bin, paymentMethodId);
        if (result.success()) {
            return ResponseEntity.ok(result.payload().get("installments"));
        }
        return ResponseEntity.badRequest().body(result.payload());
    }

    @GetMapping("/analytics")
    public ResponseEntity<Map<String, Object>> getAnalyticsConfig() {
        log.info("[DEBUG] Fetching public analytics configuration");
        
        List<SystemConfig> allConfigs = systemConfigService.listAll();
        Map<String, String> configMap = allConfigs.stream()
                .filter(c -> c.key().startsWith("ANALYTICS_"))
                .collect(Collectors.toMap(SystemConfig::key, SystemConfig::value));
                
        boolean ga4Enabled = Boolean.parseBoolean(configMap.getOrDefault("ANALYTICS_GA4_ENABLED", "false"));
        String ga4MeasurementId = configMap.getOrDefault("ANALYTICS_GA4_MEASUREMENT_ID", "");
        
        boolean adsEnabled = Boolean.parseBoolean(configMap.getOrDefault("ANALYTICS_ADS_ENABLED", "false"));
        String adsConversionId = configMap.getOrDefault("ANALYTICS_ADS_CONVERSION_ID", "");
        
        // Retornamos estritamente IDs públicos necessários para o tracking de frontend.
        Map<String, Object> responseConfig = new HashMap<>();
        responseConfig.put("ga4Enabled", ga4Enabled);
        responseConfig.put("ga4MeasurementId", ga4Enabled ? ga4MeasurementId : null);
        responseConfig.put("adsEnabled", adsEnabled);
        responseConfig.put("adsConversionId", adsEnabled ? adsConversionId : null);
        
        return ResponseEntity.ok(responseConfig);
    }
}

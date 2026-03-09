package com.atelie.ecommerce.api.serviceengine.driver.payment;

import com.atelie.ecommerce.api.serviceengine.ServiceDriver;
import com.atelie.ecommerce.api.serviceengine.util.DriverConfigReader;
import com.atelie.ecommerce.domain.service.model.ServiceType;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Component
public class MercadoPagoPaymentDriver implements ServiceDriver {
    private static final Logger log = LoggerFactory.getLogger(MercadoPagoPaymentDriver.class);

    private final RestClient restClient;
    private final Environment env;

    public MercadoPagoPaymentDriver(Environment env) {
        this.env = env;

        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5000);
        factory.setReadTimeout(15000);

        this.restClient = RestClient.builder()
                .requestFactory(factory)
                .build();
    }

    @Override
    public String driverKey() {
        return "payment.mercadopago";
    }

    @Override
    public ServiceType serviceType() {
        return ServiceType.PAYMENT;
    }

    @Override
    public Map<String, Object> execute(Map<String, Object> request, Map<String, Object> config) {
        String action = (String) request.getOrDefault("action", "CREATE");

        if ("REFUND".equalsIgnoreCase(action)) {
            return executeRefund(request, config);
        }

        return executePayment(request, config);
    }

    private Map<String, Object> executeRefund(Map<String, Object> request, Map<String, Object> config) {
        try {
            String accessToken = getAccessToken(config);
            String paymentId = (String) request.get("paymentId");
            BigDecimal amount = (BigDecimal) request.get("amount");

            if (paymentId == null) {
                return Map.of("error", true, "message", "ID do pagamento ausente para estorno");
            }

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(accessToken);
            headers.set("X-Idempotency-Key", UUID.randomUUID().toString());

            Map<String, Object> refundRequest = new HashMap<>();
            if (amount != null) {
                refundRequest.put("amount", amount);
            }

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(refundRequest, headers);
            String apiUrl = env.getProperty("MP_API_URL_REFUND",
                    "https://api.mercadopago.com/v1/payments/" + paymentId + "/refunds");

            log.info("[MP-REFUND] Solicitando estorno para pagamento {}", paymentId);
            Map response = restClient.post()
                    .uri(apiUrl.trim())
                    .headers(h -> h.addAll(headers))
                    .body(refundRequest)
                    .retrieve()
                    .body(Map.class);

            Map<String, Object> result = new HashMap<>();
            result.put("provider", "MERCADO_PAGO");
            if (response != null) {
                result.put("status", response.get("status"));
                result.put("refund_id", response.get("id"));
            }
            return result;
        } catch (Exception e) {
            log.error("[MP-REFUND] Erro ao processar estorno", e);
            return Map.of("error", true, "message", "Erro MP Refund: " + e.getMessage());
        }
    }

    private Map<String, Object> executePayment(Map<String, Object> request, Map<String, Object> config) {
        String paymentMethodId = (String) request.getOrDefault("payment_method_id", "pix");
        String accessToken = getAccessToken(config);
        String notificationUrl = (String) config.get("notification_url");
        BigDecimal amount = (BigDecimal) request.get("amount");
        String email = (String) request.get("email");
        String externalRef = (String) request.get("orderId");
        String token = (String) request.get("token"); // Token do cartão se for credit_card

        Map<String, Object> mpRequest = new HashMap<>();
        mpRequest.put("transaction_amount", amount);
        mpRequest.put("description", "Pedido " + externalRef);
        mpRequest.put("payment_method_id", paymentMethodId);
        mpRequest.put("external_reference", externalRef);

        if ("credit_card".equals(paymentMethodId)) {
            if (token == null || token.isBlank()) {
                return Map.of("error", true, "message", "Token do cartão ausente para pagamento via crédito");
            }
            mpRequest.put("token", token);
            mpRequest.put("installments", request.getOrDefault("installments", 1));
        }

        Map<String, Object> payer = new HashMap<>();
        payer.put("email", email);

        // Dados adicionais do payer para cartão (opcional mas recomendado)
        if (request.containsKey("identification_number")) {
            Map<String, String> identification = new HashMap<>();
            identification.put("type", "CPF");
            identification.put("number", (String) request.get("identification_number"));
            payer.put("identification", identification);
        }

        mpRequest.put("payer", payer);

        if (notificationUrl != null && !notificationUrl.isBlank()) {
            mpRequest.put("notification_url", notificationUrl);
        }

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(accessToken);
            headers.set("X-Idempotency-Key", UUID.randomUUID().toString());

            String apiUrl = env.getProperty("MP_API_URL", "https://api.mercadopago.com/v1/payments");

            Map response = restClient.post()
                    .uri(apiUrl.trim())
                    .headers(h -> h.addAll(headers))
                    .body(mpRequest)
                    .retrieve()
                    .body(Map.class);

            Map<String, Object> result = new HashMap<>();
            result.put("provider", "MERCADO_PAGO");

            if (response != null) {
                String status = (String) response.get("status");
                result.put("status", status);
                result.put("external_id", response.get("id"));
                result.put("status_detail", response.get("status_detail"));
                
                // Retornar a publicKey usada no processamento para que o Service trace o modo Sandbox
                String publicKey = getPublicKey(config);
                if (publicKey != null) {
                	result.put("mp_public_key_used", publicKey);
                }

                if ("pix".equals(paymentMethodId)) {
                    Map poi = (Map) response.get("point_of_interaction");
                    if (poi != null) {
                        Map transData = (Map) poi.get("transaction_data");
                        if (transData != null) {
                            result.put("qr_code", transData.get("qr_code"));
                            result.put("qr_code_base64", transData.get("qr_code_base64"));
                        }
                    }
                }
            }
            return result;
        } catch (Exception e) {
            return Map.of("error", true, "message", "Erro MP: " + e.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    private String getAccessToken(Map<String, Object> config) {
        String mode = (String) config.getOrDefault("mode", "production");
        Map<String, Object> targetCredentials = extractCredentialsBlock(config, mode);

        String accessToken = targetCredentials != null ? (String) targetCredentials.get("accessToken") : null;

        if (accessToken == null || accessToken.isBlank()) {
            throw new IllegalArgumentException("access_token (Config MP) não foi encontrado no banco de dados.");
        }
        return accessToken;
    }

    @SuppressWarnings("unchecked")
    private String getPublicKey(Map<String, Object> config) {
        String mode = (String) config.getOrDefault("mode", "production");
        Map<String, Object> targetCredentials = extractCredentialsBlock(config, mode);

        return targetCredentials != null ? (String) targetCredentials.get("publicKey") : null;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> extractCredentialsBlock(Map<String, Object> config, String mode) {
        if ("sandbox".equalsIgnoreCase(mode) && config.get("test_credentials") instanceof Map) {
            return (Map<String, Object>) config.get("test_credentials");
        }
        
        if ("production".equalsIgnoreCase(mode) && config.get("production_credentials") instanceof Map) {
            return (Map<String, Object>) config.get("production_credentials");
        }
        
        // Fallback for legacy configs before dual keys update
        if (config.get("credentials") instanceof Map) {
            return (Map<String, Object>) config.get("credentials");
        }
        
        return null;
    }
}

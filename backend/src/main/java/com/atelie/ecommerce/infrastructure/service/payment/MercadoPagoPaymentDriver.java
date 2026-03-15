package com.atelie.ecommerce.infrastructure.service.payment;

import com.atelie.ecommerce.api.serviceengine.ServiceDriver;
import com.atelie.ecommerce.domain.service.model.ServiceType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Component
public class MercadoPagoPaymentDriver implements ServiceDriver {
    private static final Logger log = LoggerFactory.getLogger(MercadoPagoPaymentDriver.class);

    private final RestClient restClient;
    private final Environment env;

    public MercadoPagoPaymentDriver(Environment env, RestClient.Builder restClientBuilder) {
        this.env = env;
        this.restClient = restClientBuilder.build();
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
        if ("GET_INSTALLMENTS".equalsIgnoreCase(action)) {
            return executeGetInstallments(request, config);
        }
        return executePayment(request, config);
    }

    private Map<String, Object> executeGetInstallments(Map<String, Object> request, Map<String, Object> config) {
        try {
            String accessToken = getAccessToken(config);
            BigDecimal amount = new BigDecimal(request.get("amount").toString());
            String url = getBaseUrl() + "/v1/payment_methods/installments?amount=" + amount;

            log.info("[MP-INSTALLMENTS] Consultando parcelas para valor: {}", amount);

            java.util.List response = restClient.get()
                    .uri(url)
                    .headers(h -> h.setBearerAuth(accessToken))
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, (req, res) -> {
                        String responseBody = "";
                        try {
                            responseBody = new String(res.getBody().readAllBytes());
                        } catch (Exception ignore) {}
                        throw new RuntimeException("Mercado Pago API Installments Error: " + res.getStatusCode() + " - " + responseBody);
                    })
                    .body(java.util.List.class);

            Map<String, Object> result = new HashMap<>();
            result.put("installments", response);
            return result;
        } catch (Exception e) {
            log.error("[MP-INSTALLMENTS] Erro", e);
            return Map.of("error", true, "message", e.getMessage());
        }
    }

    private Map<String, Object> executePayment(Map<String, Object> request, Map<String, Object> config) {
        try {
            String accessToken = getAccessToken(config);
            String url = getBaseUrl() + "/v1/payments";

            Map<String, Object> mpRequest = new HashMap<>();
            mpRequest.put("transaction_amount", request.get("amount"));
            mpRequest.put("description", "Pedido " + request.get("orderId"));
            mpRequest.put("payment_method_id", request.getOrDefault("payment_method_id", "pix"));
            mpRequest.put("external_reference", request.get("orderId"));
            
            Map<String, Object> payer = new HashMap<>();
            payer.put("email", request.get("email"));
            mpRequest.put("payer", payer);

            if ("credit_card".equals(request.get("payment_method_id"))) {
                String token = (String) request.get("token");
                if (token == null || token.isBlank()) {
                    return Map.of("error", true, "message", "Token do cartão ausente para pagamento via crédito");
                }
                mpRequest.put("token", token);
                mpRequest.put("installments", request.getOrDefault("installments", 1));
            }

            Map mpResponse = restClient.post()
                    .uri(url)
                    .headers(h -> {
                        h.setContentType(MediaType.APPLICATION_JSON);
                        h.setBearerAuth(accessToken);
                        h.set("X-Idempotency-Key", UUID.randomUUID().toString());
                    })
                    .body(mpRequest)
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, (req, res) -> {
                        String responseBody = "";
                        try {
                            responseBody = new String(res.getBody().readAllBytes());
                        } catch (Exception ignore) {}
                        throw new RuntimeException("Mercado Pago API Error: " + res.getStatusCode() + " - " + responseBody);
                    })
                    .body(Map.class);

            Map<String, Object> result = new HashMap<>();
            if (mpResponse != null) {
                result.put("status", mpResponse.get("status"));
                result.put("status_detail", mpResponse.get("status_detail"));
                result.put("external_id", mpResponse.get("id"));
                
                if (mpResponse.get("point_of_interaction") instanceof Map poi
                        && poi.get("transaction_data") instanceof Map td) {
                    result.put("qr_code", td.get("qr_code"));
                    result.put("qr_code_base64", td.get("qr_code_base64"));
                }
            }
            return result;
        } catch (Exception e) {
            log.error("[MP-PAYMENT] Erro", e);
            return Map.of("error", true, "message", e.getMessage());
        }
    }

    private Map<String, Object> executeRefund(Map<String, Object> request, Map<String, Object> config) {
        try {
            String accessToken = getAccessToken(config);
            String paymentId = (String) request.get("paymentId");
            String url = getBaseUrl() + "/v1/payments/" + paymentId + "/refunds";

            Map mpResponse = restClient.post()
                    .uri(url)
                    .headers(h -> h.setBearerAuth(accessToken))
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, (req, res) -> {
                        String responseBody = "";
                        try {
                            responseBody = new String(res.getBody().readAllBytes());
                        } catch (Exception ignore) {}
                        throw new RuntimeException("Mercado Pago API Refund Error: " + res.getStatusCode() + " - " + responseBody);
                    })
                    .body(Map.class);

            Map<String, Object> result = new HashMap<>();
            if (mpResponse != null) {
                result.put("status", mpResponse.get("status"));
                result.put("refund_id", mpResponse.get("id"));
            }
            return result;
        } catch (Exception e) {
            log.error("[MP-REFUND] Erro", e);
            return Map.of("error", true, "message", e.getMessage());
        }
    }

    private String getAccessToken(Map<String, Object> config) {
        String mode = (String) config.getOrDefault("mode", "sandbox");
        Map credentials = "sandbox".equalsIgnoreCase(mode) ? (Map) config.get("test_credentials") : (Map) config.get("production_credentials");
        return credentials != null ? (String) credentials.get("accessToken") : null;
    }

    private String getBaseUrl() {
        return env.getProperty("MP_API_URL", "https://api.mercadopago.com");
    }
}

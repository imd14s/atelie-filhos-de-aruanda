package com.atelie.ecommerce.infrastructure.service.payment;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.client.RestClientTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;

/**
 * DDT Tests - MercadoPago Payment Driver Webhook Config Resolution.
 *
 * <p>
 * COVERAGE MATRIX (notification_url key resolution):
 * - T01: Key "url" present → uses url value
 * - T02: Key "resourceUri" present (legacy) → uses resourceUri value
 * - T03: Both keys present → "url" takes precedence
 * - BV01: URL empty string → notification_url absent from payload
 * - BV02: URL whitespace-only → notification_url absent from payload
 * - BV03: webhooksConfig null → notification_url absent from payload
 * - BV04: webhooksConfig empty map → notification_url absent from payload
 * - SEC01: URL with XSS javascript: → still sends (MP rejects downstream)
 * - SEC02: URL with SSRF http://169.254.169.254/ → sends (MP server doesn't use)
 *
 * <p>
 * EXPECTS: the driver reads "url" first (consistent with v0.2, MP docs,
 * and dashboard MercadoPagoForm), falling back to "resourceUri" for legacy configs.
 *
 * @param scenario the webhook config scenario to validate
 */
@RestClientTest(MercadoPagoPaymentDriver.class)
@org.springframework.test.context.ActiveProfiles("test")
class MercadoPagoDriverWebhookConfigDDTTest {

    @Autowired
    private MercadoPagoPaymentDriver driver;

    @Autowired
    private MockRestServiceServer server;

    private static final String MP_API_URL = "https://api.mercadopago.com/v1/payments";

    @BeforeEach
    void resetServer() {
        server.reset();
    }

    /**
     * Validates that the notification_url key resolution in the payment payload
     * matches the expected behavior per the DDT matrix.
     *
     * @param scenario the webhook config scenario
     */
    @Nested
    @DisplayName("Webhook Config Key Resolution - notification_url")
    class WebhookConfigResolution {

        @ParameterizedTest(name = "{0}")
        @MethodSource("com.atelie.ecommerce.infrastructure.service.payment.MercadoPagoDriverWebhookConfigDDTTest#provideWebhookConfigScenarios")
        @DisplayName("[WEBHOOK-CONFIG] notification_url key resolution")
        void webhookConfig_ShouldResolveNotificationUrl(WebhookConfigScenario scenario) {
            String mockResponse = """
                    {
                      "id": 999888777,
                      "status": "pending",
                      "status_detail": "pending_waiting_transfer",
                      "payment_method_id": "pix",
                      "point_of_interaction": {
                        "type": "PIX",
                        "transaction_data": {
                          "qr_code": "00020126580014br.gov.bcb.pix",
                          "qr_code_base64": "iVBORw0KGgo"
                        }
                      }
                    }
                    """;

            if (scenario.expectNotificationUrlInPayload()) {
                server.expect(requestTo(MP_API_URL))
                        .andExpect(method(org.springframework.http.HttpMethod.POST))
                        .andExpect(jsonPath("$.notification_url").value(scenario.expectedNotificationUrl()))
                        .andRespond(withSuccess(mockResponse, MediaType.APPLICATION_JSON));
            } else {
                server.expect(requestTo(MP_API_URL))
                        .andExpect(method(org.springframework.http.HttpMethod.POST))
                        .andRespond(withSuccess(mockResponse, MediaType.APPLICATION_JSON));
            }

            Map<String, Object> request = buildBasePixRequest();
            Map<String, Object> config = buildConfigWithWebhooks(scenario.webhooksConfig());

            Map<String, Object> result = driver.execute(request, config);

            assertNotNull(result, "Result must not be null");
            if (scenario.expectNotificationUrlInPayload()) {
                assertEquals("pending", result.get("status"),
                        "PIX payment must return 'pending' status");
            }
        }
    }

    static Stream<WebhookConfigScenario> provideWebhookConfigScenarios() {
        return Stream.of(
                new WebhookConfigScenario(
                        "T01: Key 'url' present",
                        "LOW",
                        Map.of("url", "https://x.io/webhook"),
                        "https://x.io/webhook",
                        true),
                new WebhookConfigScenario(
                        "T02: Key 'resourceUri' present (legacy fallback)",
                        "LOW",
                        Map.of("resourceUri", "https://x.io/webhook"),
                        "https://x.io/webhook",
                        true),
                new WebhookConfigScenario(
                        "T03: Both keys; 'url' takes precedence",
                        "LOW",
                        Map.of("url", "https://a.io", "resourceUri", "https://b.io"),
                        "https://a.io",
                        true),
                new WebhookConfigScenario(
                        "BV01: URL empty string → notification_url absent",
                        "MEDIUM",
                        Map.of("url", ""),
                        null,
                        false),
                new WebhookConfigScenario(
                        "BV02: URL whitespace-only → notification_url absent",
                        "MEDIUM",
                        Map.of("url", "   "),
                        null,
                        false),
                new WebhookConfigScenario(
                        "BV03: webhooksConfig null → notification_url absent",
                        "LOW",
                        null,
                        null,
                        false),
                new WebhookConfigScenario(
                        "BV04: webhooksConfig empty map → notification_url absent",
                        "LOW",
                        Map.of(),
                        null,
                        false),
                new WebhookConfigScenario(
                        "SEC01: XSS javascript: URL → still sends (MP rejects downstream)",
                        "HIGH",
                        Map.of("url", "javascript:alert(1)"),
                        "javascript:alert(1)",
                        true),
                new WebhookConfigScenario(
                        "SEC02: SSRF http://169.254.169.254/ → sends (MP server doesn't use)",
                        "HIGH",
                        Map.of("url", "http://169.254.169.254/"),
                        "http://169.254.169.254/",
                        true));
    }

    /**
     * Builds a minimal PIX payment request for testing webhook config resolution.
     *
     * @return a basic PIX payment request map
     */
    private Map<String, Object> buildBasePixRequest() {
        Map<String, Object> request = new HashMap<>();
        request.put("orderId", "ORDER-WH-CONFIG-TEST");
        request.put("amount", new BigDecimal("100.00"));
        request.put("payment_method_id", "pix");
        request.put("customerEmail", "webhook@test.com");
        request.put("customerDocument", "12345678909");
        return request;
    }

    /**
     * Builds a driver config map with a webhooks section.
     * If webhooksConfig is null, the config will not contain a "webhooks" key.
     *
     * @param webhooksConfig the webhooks sub-map, or null
     * @return the full config map
     */
    private Map<String, Object> buildConfigWithWebhooks(Map<String, Object> webhooksConfig) {
        Map<String, Object> config = new HashMap<>();
        if (webhooksConfig != null) {
            config.put("webhooks", webhooksConfig);
        }
        return config;
    }

    /**
     * Test scenario record for webhook config key resolution.
     *
     * @param scenarioId unique identifier
     * @param securityLevel LOW, MEDIUM, or HIGH
     * @param webhooksConfig the webhooks sub-map to inject, or null
     * @param expectedNotificationUrl the expected notification_url value, or null if absent
     * @param expectNotificationUrlInPayload whether notification_url should appear in the MP payload
     */
    record WebhookConfigScenario(
            String scenarioId,
            String securityLevel,
            Map<String, Object> webhooksConfig,
            String expectedNotificationUrl,
            boolean expectNotificationUrlInPayload) {
    }
}

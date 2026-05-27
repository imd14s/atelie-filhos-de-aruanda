package com.atelie.ecommerce.integration;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

/**
 * Smoke test that hits Mercado Pago's sandbox using a real access token.
 * <p>
 * Gated by the {@code MP_SANDBOX_ACCESS_TOKEN} env var so CI doesn't fail when
 * the sandbox is unreachable or the token is rotated. Run manually before a
 * release to catch contract drift (renamed fields, changed status codes) that
 * unit tests with mocks would silently pass.
 * <p>
 * Use a Mercado Pago test access token (begins with {@code TEST-}) and a test
 * card token created via the MP test card simulator.
 */
@EnabledIfEnvironmentVariable(named = "MP_SANDBOX_ACCESS_TOKEN", matches = "TEST-.+")
class MercadoPagoSandboxSmokeTest {

    private static final Logger log = LoggerFactory.getLogger(MercadoPagoSandboxSmokeTest.class);
    private static final String MP_BASE_URL = "https://api.mercadopago.com";

    private RestClient buildClient() {
        return RestClient.builder()
                .baseUrl(MP_BASE_URL)
                .defaultHeaders(headers -> {
                    headers.set(HttpHeaders.AUTHORIZATION,
                            "Bearer " + System.getenv("MP_SANDBOX_ACCESS_TOKEN"));
                    headers.setContentType(MediaType.APPLICATION_JSON);
                })
                .build();
    }

    @Test
    @DisplayName("[SANDBOX] /v1/payment_methods responds with at least PIX or card")
    void paymentMethodsEndpoint_ShouldRespond() {
        @SuppressWarnings("unchecked")
        java.util.List<Map<String, Object>> body = buildClient().get()
                .uri("/v1/payment_methods")
                .retrieve()
                .body(java.util.List.class);

        assertNotNull(body, "MP /v1/payment_methods must return a non-null list");
        assertTrue(body.size() > 0, "MP sandbox should expose at least one payment method");
        boolean hasPixOrCard = body.stream().anyMatch(entry -> {
            Object id = entry.get("id");
            String name = id != null ? id.toString().toLowerCase() : "";
            return name.contains("pix") || name.contains("visa") || name.contains("master")
                    || name.contains("credit") || name.contains("debit");
        });
        assertTrue(hasPixOrCard, "expected at least one PIX or card method in MP sandbox response");
        log.info("MP sandbox smoke OK — {} payment methods returned", body.size());
    }

    @Test
    @DisplayName("[SANDBOX] /v1/payments with amount=0 is rejected by MP (contract sanity)")
    void zeroAmountPayment_ShouldBeRejected() {
        try {
            buildClient().post()
                    .uri("/v1/payments")
                    .body(Map.of(
                            "transaction_amount", BigDecimal.ZERO,
                            "description", "atelie-sandbox-smoke",
                            "payment_method_id", "pix",
                            "payer", Map.of("email", "test_user_smoke@testuser.com")))
                    .retrieve()
                    .body(String.class);
        } catch (org.springframework.web.client.HttpClientErrorException expected) {
            assertTrue(expected.getStatusCode().is4xxClientError(),
                    "MP must reject amount=0 with a 4xx — got: " + expected.getStatusCode());
            log.info("MP sandbox correctly rejected amount=0 with {}", expected.getStatusCode());
            return;
        }
        org.junit.jupiter.api.Assertions.fail("MP sandbox accepted amount=0 — contract changed?");
    }
}

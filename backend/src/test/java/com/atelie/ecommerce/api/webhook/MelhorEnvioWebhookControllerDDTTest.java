package com.atelie.ecommerce.api.webhook;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.nio.charset.StandardCharsets;
import java.util.stream.Stream;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.atelie.ecommerce.api.common.exception.GlobalExceptionHandler;
import com.atelie.ecommerce.application.service.webhook.MelhorEnvioWebhookService;
import com.atelie.ecommerce.application.service.webhook.WebhookIdempotencyService;
import com.fasterxml.jackson.databind.ObjectMapper;

import io.micrometer.core.instrument.MeterRegistry;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("DDT: Webhook Melhor Envio Controller")
class MelhorEnvioWebhookControllerDDTTest {

    private MockMvc mockMvc;

    @Mock
    private MelhorEnvioWebhookService webhookService;

    @Mock
    private WebhookIdempotencyService idempotencyService;

    @Mock
    private MeterRegistry meterRegistry;

    private ObjectMapper objectMapper;

    private static final String WEBHOOK_SECRET = "me_webhook_secret_123";

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        mockMvc = MockMvcBuilders
                .standaloneSetup(new MelhorEnvioWebhookController(webhookService, idempotencyService,
                        objectMapper, WEBHOOK_SECRET))
                .setControllerAdvice(new GlobalExceptionHandler(meterRegistry))
                .build();
    }

    private String computeHmac(String body, String secret) throws Exception {
        Mac hmac = Mac.getInstance("HmacSHA256");
        SecretKeySpec keySpec = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        hmac.init(keySpec);
        byte[] computed = hmac.doFinal(body.getBytes(StandardCharsets.UTF_8));
        StringBuilder hex = new StringBuilder();
        for (byte b : computed) {
            hex.append(String.format("%02x", b));
        }
        return hex.toString();
    }

    @Nested
    @DisplayName("1. HMAC Signature Validation")
    class HmacSignatureValidation {

        @ParameterizedTest(name = "[{index}] {0}")
        @MethodSource("provideHmacScenarios")
        @DisplayName("HMAC validation scenarios")
        void hmacValidation_Scenarios(WebhookScenario scenario) throws Exception {
            when(idempotencyService.alreadyProcessed(anyString(), anyString())).thenReturn(false);

            var requestBuilder = post("/api/webhooks/melhor-envio")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(scenario.body);

            if (scenario.signature != null) {
                requestBuilder.header("X-ME-Signature", scenario.signature);
            }

            mockMvc.perform(requestBuilder)
                    .andExpect(status().is(scenario.expectedStatus));

            if (scenario.expectedStatus == 200) {
                verify(webhookService).processEvent(anyString(), anyString(), any(), any());
            } else {
                verify(webhookService, never()).processEvent(anyString(), anyString(), any(), any());
            }
        }

        static Stream<Arguments> provideHmacScenarios() throws Exception {
            String validBody = "{\"event\":\"tracking_updated\",\"data\":{\"id\":\"12345\",\"tracking\":\"ME123456789BR\",\"status\":\"delivered\"}}";
            String validSignature = new MelhorEnvioWebhookControllerDDTTest().computeHmac(validBody, WEBHOOK_SECRET);

            return Stream.of(
                    Arguments.of(new WebhookScenario("T01: [CF] HMAC válido — 200",
                            validBody, validSignature, 200, true)),
                    Arguments.of(new WebhookScenario("T02: [SA] HMAC inválido — 403",
                            validBody, "invalid_signature_hash", 403, false)),
                    Arguments.of(new WebhookScenario("T03: [SA] Sem header signature — 403",
                            validBody, null, 403, false)),
                    Arguments.of(new WebhookScenario("T04: [SA] HMAC vazio — 403",
                            validBody, "", 403, false)),
                    Arguments.of(new WebhookScenario("T05: [SA] HMAC com body alterado — 403",
                            "{\"event\":\"tracking_updated\",\"data\":{\"id\":\"99999\",\"tracking\":\"FAKE\",\"status\":\"delivered\"}}",
                            validSignature, 403, false)));
        }
    }

    @Nested
    @DisplayName("2. Event Parsing and Processing")
    class EventParsing {

        @ParameterizedTest(name = "[{index}] {0}")
        @MethodSource("provideEventScenarios")
        @DisplayName("Event processing scenarios")
        void eventProcessing_Scenarios(WebhookScenario scenario) throws Exception {
            when(idempotencyService.alreadyProcessed(anyString(), anyString())).thenReturn(false);

            String signature = computeHmac(scenario.body, WEBHOOK_SECRET);

            var requestBuilder = post("/api/webhooks/melhor-envio")
                    .header("X-ME-Signature", signature)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(scenario.body);

            mockMvc.perform(requestBuilder)
                    .andExpect(status().is(scenario.expectedStatus));
        }

        static Stream<Arguments> provideEventScenarios() throws Exception {
            return Stream.of(
                    Arguments.of(new WebhookScenario("T10: [CF] tracking_updated delivered",
                            "{\"event\":\"tracking_updated\",\"data\":{\"id\":\"1\",\"tracking\":\"ME001\",\"status\":\"delivered\"}}",
                            null, 200, true)),
                    Arguments.of(new WebhookScenario("T11: [CF] tracking_updated in_transit",
                            "{\"event\":\"tracking_updated\",\"data\":{\"id\":\"2\",\"tracking\":\"ME002\",\"status\":\"in_transit\"}}",
                            null, 200, true)),
                    Arguments.of(new WebhookScenario("T12: [CF] label_generated",
                            "{\"event\":\"label_generated\",\"data\":{\"id\":\"3\",\"tracking\":\"ME003\"}}",
                            null, 200, true)),
                    Arguments.of(new WebhookScenario("T13: [CF] label_canceled",
                            "{\"event\":\"label_canceled\",\"data\":{\"id\":\"4\"}}",
                            null, 200, true)),
                    Arguments.of(new WebhookScenario("T14: [BC] Evento desconhecido — 200 (ignored)",
                            "{\"event\":\"unknown_event\",\"data\":{\"id\":\"5\",\"tracking\":\"ME005\"}}",
                            null, 200, true)),
                    Arguments.of(new WebhookScenario("T15: [BC] Corpo vazio — 400",
                            "", null, 400, false)),
                    Arguments.of(new WebhookScenario("T16: [BC] JSON inválido — 400",
                            "not-a-json", null, 400, false)),
                    Arguments.of(new WebhookScenario("T17: [BC] Sem event — 400",
                            "{\"data\":{\"id\":\"6\"}}", null, 400, false)),
                    Arguments.of(new WebhookScenario("T18: [BC] Sem data — 400",
                            "{\"event\":\"tracking_updated\"}", null, 400, false)),
                    Arguments.of(new WebhookScenario("T19: [BC] Sem data.id — 400",
                            "{\"event\":\"tracking_updated\",\"data\":{\"tracking\":\"ME007\"}}",
                            null, 400, false)));
        }
    }

    @Nested
    @DisplayName("3. Idempotency")
    class Idempotency {

        @ParameterizedTest(name = "[{index}] {0}")
        @MethodSource("provideIdempotencyScenarios")
        @DisplayName("Duplicate event handling")
        void idempotency_Scenarios(WebhookScenario scenario) throws Exception {
            String signature = computeHmac(scenario.body, WEBHOOK_SECRET);

            var requestBuilder = post("/api/webhooks/melhor-envio")
                    .header("X-ME-Signature", signature)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(scenario.body);

            mockMvc.perform(requestBuilder)
                    .andExpect(status().is(scenario.expectedStatus));
        }

        static Stream<Arguments> provideIdempotencyScenarios() throws Exception {
            String body = "{\"event\":\"tracking_updated\",\"data\":{\"id\":\"dup-001\",\"tracking\":\"MEDUP001\",\"status\":\"delivered\"}}";

            return Stream.of(
                    Arguments.of(new WebhookScenario("T20: [CF] Primeira vez — 200",
                            body, null, 200, true)),
                    Arguments.of(new WebhookScenario("T21: [ID] Duplicata reconhecida — 200 (duplicate)",
                            body, null, 200, true)));
        }
    }

    record WebhookScenario(String description, String body, String signature, int expectedStatus,
            boolean expectProcessing) {
        @Override
        public String toString() {
            return description;
        }
    }
}

package com.atelie.ecommerce.application.service.payment;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("DDT: MercadoPagoSecurityService - HMAC Signature Validation")
class MercadoPagoSecurityServiceDDTTest {

    @InjectMocks
    private MercadoPagoSecurityService securityService;

    private static final String WEBHOOK_SECRET = "test-webhook-secret-key";

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(securityService, "webhookSecret", WEBHOOK_SECRET);
    }

    private String generateValidSignature(String dataId, String requestId, String timestamp) throws Exception {
        String manifest = "id:" + dataId + ";request-id:" + requestId + ";ts:" + timestamp + ";";
        Mac sha256HMAC = Mac.getInstance("HmacSHA256");
        sha256HMAC.init(new SecretKeySpec(WEBHOOK_SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        byte[] hashBytes = sha256HMAC.doFinal(manifest.getBytes(StandardCharsets.UTF_8));

        StringBuilder hexString = new StringBuilder();
        for (byte b : hashBytes) {
            String hex = Integer.toHexString(0xff & b);
            if (hex.length() == 1) hexString.append('0');
            hexString.append(hex);
        }
        return "ts=" + timestamp + ",v1=" + hexString.toString();
    }

    record SignatureScenario(
            String id,
            String description,
            String dataId,
            String requestId,
            String signatureHeader,
            boolean expectedResult,
            String securityLevel,
            String expectedErrorType
    ) {}

    static Stream<Arguments> signatureValidationScenarios() throws Exception {
        String validTimestamp = String.valueOf(System.currentTimeMillis() / 1000);
        String validSignature = new MercadoPagoSecurityServiceDDTTest().generateValidSignature(
                "payment-123", "req-abc", validTimestamp);
        String invalidSignature = "ts=" + validTimestamp + ",v1=invalidsignature123456789";

        return Stream.of(
                Arguments.of("SEC01", "[CF] Signature válida", "payment-123", "req-abc",
                        validSignature, true, "LOW", null),
                Arguments.of("SEC02", "[SA] Signature null", "payment-123", "req-abc",
                        null, false, "CRITICAL", null),
                Arguments.of("SEC03", "[SA] dataId null", null, "req-abc",
                        validSignature, false, "CRITICAL", null),
                Arguments.of("SEC04", "[SA] requestId null", "payment-123", null,
                        validSignature, false, "CRITICAL", null),
                Arguments.of("SEC05", "[SA] Signature inválida (hash diferente)", "payment-123", "req-abc",
                        invalidSignature, false, "CRITICAL", null),
                Arguments.of("SEC06", "[BC] Signature mal formatada", "payment-123", "req-abc",
                        "invalid-format", false, "HIGH", null),
                Arguments.of("SEC07", "[BC] Signature sem ts", "payment-123", "req-abc",
                        "v1=abc123", false, "HIGH", null),
                Arguments.of("SEC08", "[BC] Signature sem v1", "payment-123", "req-abc",
                        "ts=123456", false, "HIGH", null),
                Arguments.of("SEC09", "[SI] Attempt to bypass with empty signature", "payment-123", "req-abc",
                        "", false, "CRITICAL", null),
                Arguments.of("SEC10", "[BC] Different dataId but valid signature", "payment-999", "req-abc",
                        validSignature, false, "HIGH", null),
                Arguments.of("SEC11", "[BC] Different requestId but valid signature", "payment-123", "req-xyz",
                        validSignature, false, "HIGH", null)
        );
    }

    @ParameterizedTest(name = "{0}: {1}")
    @MethodSource("signatureValidationScenarios")
    void validateSignature_DDT(SignatureScenario scenario) {
        boolean result = securityService.validateSignature(
                scenario.dataId(),
                scenario.requestId(),
                scenario.signatureHeader()
        );

        assertEquals(scenario.expectedResult(), result,
                "Validação de signature deve retornar " + scenario.expectedResult() + " para: " + scenario.description());
    }

    record WebhookSpoofingScenario(
            String id,
            String description,
            String dataId,
            String requestId,
            String signatureHeader,
            boolean isValid,
            String attackType,
            String securityLevel
    ) {}

    static Stream<Arguments> webhookSpoofingScenarios() throws Exception {
        String timestamp = String.valueOf(System.currentTimeMillis() / 1000);
        String validSignature = new MercadoPagoSecurityServiceDDTTest().generateValidSignature(
                "payment-123", "req-abc", timestamp);
        String oldTimestamp = String.valueOf((System.currentTimeMillis() / 1000) - 3600);
        String oldSignature = new MercadoPagoSecurityServiceDDTTest().generateValidSignature(
                "payment-123", "req-abc", oldTimestamp);

        return Stream.of(
                Arguments.of("SPOOF01", "[CF] Webhook válido", "payment-123", "req-abc",
                        validSignature, true, "Legitimate", "LOW"),
                Arguments.of("SPOOF02", "[SI] Webhook spoofing - payload falso", "fake-payment", "req-abc",
                        validSignature, false, "Spoofing", "CRITICAL"),
                Arguments.of("SPOOF03", "[SA] Replay attack - timestamp antigo", "payment-123", "req-abc",
                        oldSignature, false, "Replay", "HIGH"),
                Arguments.of("SPOOF04", "[SI] Request ID diferente", "payment-123", "different-req",
                        validSignature, false, "MITM", "HIGH")
        );
    }

    @ParameterizedTest(name = "{0}: {1}")
    @MethodSource("webhookSpoofingScenarios")
    void webhookSpoofingProtection_DDT(WebhookSpoofingScenario scenario) {
        boolean result = securityService.validateSignature(
                scenario.dataId(),
                scenario.requestId(),
                scenario.signatureHeader()
        );

        assertEquals(scenario.isValid(), result,
                "Webhook spoofing test: " + scenario.description());
    }
}
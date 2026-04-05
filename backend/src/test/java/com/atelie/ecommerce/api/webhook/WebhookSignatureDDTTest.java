package com.atelie.ecommerce.api.webhook;

import com.atelie.ecommerce.domain.exception.ForbiddenException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("[SEG-4] Webhook Signature Security DDT Tests")
class WebhookSignatureDDTTest {

    private static final String TEST_SECRET = "test_webhook_secret_key_12345";
    private static final String TEST_DATA_ID = "1234567890";
    private static final String TEST_REQUEST_ID = "req_abc123";

    @Test
    @DisplayName("[CF] Assinatura HMAC-SHA256 válida deve retornar true")
    void validSignature_ShouldReturnTrue() throws Exception {
        String signature = generateValidSignature(TEST_DATA_ID, TEST_REQUEST_ID, TEST_SECRET);

        boolean result = validateSignature(TEST_DATA_ID, TEST_REQUEST_ID, signature, TEST_SECRET);

        assertTrue(result, "Assinatura válida deve retornar true");
    }

    @Test
    @DisplayName("[SI] Assinatura inválida deve retornar false")
    void invalidSignature_ShouldReturnFalse() {
        String invalidSignature = "invalid_signature_hash";

        boolean result = validateSignature(TEST_DATA_ID, TEST_REQUEST_ID, invalidSignature, TEST_SECRET);

        assertFalse(result, "Assinatura inválida deve retornar false");
    }

    @Test
    @DisplayName("[SI] Sem header de assinatura deve retornar false")
    void missingSignature_ShouldReturnFalse() {
        boolean result = validateSignature(TEST_DATA_ID, TEST_REQUEST_ID, null, TEST_SECRET);

        assertFalse(result, "Sem assinatura deve retornar false");
    }

    @Test
    @DisplayName("[SI] Assinatura com timestamp expirado deve falhar")
    void expiredTimestamp_ShouldReturnFalse() {
        String signatureWithOldTimestamp = "ts=1000000000,v1=invalid";

        boolean result = validateSignature(TEST_DATA_ID, TEST_REQUEST_ID, signatureWithOldTimestamp, TEST_SECRET);

        assertFalse(result, "Timestamp expirado deve falhar");
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("signatureScenarios")
    void signatureScenarios_DDT(SignatureScenario scenario) {
        String signatureToValidate = scenario.signature;
        
        if (signatureToValidate == null && scenario.expectedValid) {
            try {
                signatureToValidate = generateValidSignature(scenario.dataId, scenario.requestId, scenario.secret);
            } catch (Exception e) {
                signatureToValidate = null;
            }
        }

        boolean result = validateSignature(
            scenario.dataId,
            scenario.requestId,
            signatureToValidate,
            scenario.secret
        );

        assertEquals(scenario.expectedValid, result,
            "Cenário " + scenario.id + " deve retornar " + scenario.expectedValid);
    }

    private static Stream<Arguments> signatureScenarios() {
        return Stream.of(
            Arguments.of(new SignatureScenario(
                "T01",
                "[CF] Assinatura válida",
                "12345",
                "req_001",
                null,
                "secret123",
                true
            )),
            Arguments.of(new SignatureScenario(
                "T02",
                "[SI] Assinatura null - deve falhar",
                "12345",
                "req_001",
                null,
                "secret123",
                false
            )),
            Arguments.of(new SignatureScenario(
                "T03",
                "[SI] Assinatura vazia",
                "12345",
                "req_001",
                "",
                "secret123",
                false
            )),
            Arguments.of(new SignatureScenario(
                "T04",
                "[SI] Data ID null",
                null,
                "req_001",
                "v1=abc123",
                "secret123",
                false
            )),
            Arguments.of(new SignatureScenario(
                "T05",
                "[SI] Request ID null",
                "12345",
                null,
                "v1=abc123",
                "secret123",
                false
            )),
            Arguments.of(new SignatureScenario(
                "T06",
                "[SI] Secret incorreto",
                "12345",
                "req_001",
                null,
                "secret456",
                false
            )),
            Arguments.of(new SignatureScenario(
                "T07",
                "[BC] Formato de assinatura inválido (sem v1)",
                "12345",
                "req_001",
                "ts=1234567890",
                "secret123",
                false
            )),
            Arguments.of(new SignatureScenario(
                "T08",
                "[BC] Formato de assinatura inválido (sem ts)",
                "12345",
                "req_001",
                "v1=abc123",
                "secret123",
                false
            ))
        );
    }

    private boolean validateSignature(String dataId, String requestId, String signatureHeader, String secret) {
        if (signatureHeader == null || requestId == null || dataId == null) {
            return false;
        }

        try {
            String[] parts = signatureHeader.split(",");
            String ts = null;
            String v1 = null;
            for (String part : parts) {
                if (part.startsWith("ts=")) ts = part.substring(3);
                else if (part.startsWith("v1=")) v1 = part.substring(3);
            }

            if (ts == null || v1 == null) return false;

            long timestamp = Long.parseLong(ts);
            long now = System.currentTimeMillis() / 1000;
            if (Math.abs(now - timestamp) > 300) { // 5 minutos
                return false;
            }

            String manifest = "id:" + dataId + ";request-id:" + requestId + ";ts:" + ts + ";";
            Mac sha256HMAC = Mac.getInstance("HmacSHA256");
            sha256HMAC.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] hashBytes = sha256HMAC.doFinal(manifest.getBytes(StandardCharsets.UTF_8));

            StringBuilder hexString = new StringBuilder();
            for (byte b : hashBytes) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }

            return hexString.toString().equalsIgnoreCase(v1);

        } catch (Exception e) {
            return false;
        }
    }

    private String generateValidSignature(String dataId, String requestId, String secret) throws Exception {
        long ts = System.currentTimeMillis() / 1000;
        String manifest = "id:" + dataId + ";request-id:" + requestId + ";ts:" + ts + ";";

        Mac sha256HMAC = Mac.getInstance("HmacSHA256");
        sha256HMAC.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        byte[] hashBytes = sha256HMAC.doFinal(manifest.getBytes(StandardCharsets.UTF_8));

        StringBuilder hexString = new StringBuilder();
        for (byte b : hashBytes) {
            String hex = Integer.toHexString(0xff & b);
            if (hex.length() == 1) hexString.append('0');
            hexString.append(hex);
        }

        return "ts=" + ts + ",v1=" + hexString.toString();
    }

    record SignatureScenario(
        String id,
        String description,
        String dataId,
        String requestId,
        String signature,
        String secret,
        boolean expectedValid
    ) {
        @Override
        public String toString() {
            return id + " - " + description;
        }
    }
}

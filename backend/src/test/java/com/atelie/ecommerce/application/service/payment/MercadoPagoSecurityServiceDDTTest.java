package com.atelie.ecommerce.application.service.payment;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.stream.Stream;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.atelie.ecommerce.domain.service.port.ServiceProviderConfigGateway;
import com.fasterxml.jackson.databind.ObjectMapper;

@ExtendWith(MockitoExtension.class)
@DisplayName("DDT: MercadoPagoSecurityService - HMAC Signature Validation")
class MercadoPagoSecurityServiceDDTTest {

	@InjectMocks
	private MercadoPagoSecurityService securityService;

	@Mock
	private ServiceProviderConfigGateway configGateway;

	@Mock
	private ObjectMapper objectMapper;

	private static final String WEBHOOK_SECRET = "test-webhook-secret-key";

	@BeforeEach
	void setUp() {
		ReflectionTestUtils.setField(securityService, "webhookSecret", WEBHOOK_SECRET);
		lenient().when(configGateway.findConfigJson(anyString(), anyString())).thenReturn(Optional.empty());
	}

	private String generateValidSignature(String dataId, String requestId, String timestamp) throws Exception {
		String normalizedDataId = dataId.trim().toLowerCase();
		String normalizedRequestId = requestId.trim();
		String normalizedTimestamp = timestamp.trim();
		String manifest = "id:" + normalizedDataId + ";request-id:" + normalizedRequestId + ";ts:" + normalizedTimestamp
				+ ";";
		Mac sha256HMAC = Mac.getInstance("HmacSHA256");
		sha256HMAC.init(new SecretKeySpec(WEBHOOK_SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
		byte[] hashBytes = sha256HMAC.doFinal(manifest.getBytes(StandardCharsets.UTF_8));

		StringBuilder hexString = new StringBuilder();
		for (byte b : hashBytes) {
			String hex = Integer.toHexString(0xff & b);
			if (hex.length() == 1)
				hexString.append('0');
			hexString.append(hex);
		}
		return "ts=" + normalizedTimestamp + ",v1=" + hexString.toString();
	}

	record SignatureScenario(String id, String description, String dataId, String requestId, String signatureHeader,
			boolean expectedResult, String securityLevel, String expectedErrorType) {
	}

	static Stream<SignatureScenario> signatureValidationScenarios() throws Exception {
		String validTimestamp = String.valueOf(System.currentTimeMillis() / 1000);
		String validSignature = new MercadoPagoSecurityServiceDDTTest().generateValidSignature("payment-123",
				"req-abc", validTimestamp);
		String invalidSignature = "ts=" + validTimestamp + ",v1=invalidsignature123456789";

		return Stream.of(
				new SignatureScenario("SEC01", "[CF] Signature válida", "payment-123", "req-abc", validSignature, true,
						"LOW", null),
				new SignatureScenario("SEC02", "[SA] Signature null", "payment-123", "req-abc", null, false,
						"CRITICAL", null),
				new SignatureScenario("SEC03", "[SA] dataId null", null, "req-abc", validSignature, false, "CRITICAL",
						null),
				new SignatureScenario("SEC04", "[SA] requestId null", "payment-123", null, validSignature, false,
						"CRITICAL", null),
				new SignatureScenario("SEC05", "[SA] Signature inválida (hash diferente)", "payment-123", "req-abc",
						invalidSignature, false, "CRITICAL", null),
				new SignatureScenario("SEC06", "[BC] Signature mal formatada", "payment-123", "req-abc",
						"invalid-format", false, "HIGH", null),
				new SignatureScenario("SEC07", "[BC] Signature sem ts", "payment-123", "req-abc", "v1=abc123", false,
						"HIGH", null),
				new SignatureScenario("SEC08", "[BC] Signature sem v1", "payment-123", "req-abc", "ts=123456", false,
						"HIGH", null),
				new SignatureScenario("SEC09", "[SI] Attempt to bypass with empty signature", "payment-123", "req-abc",
						"", false, "CRITICAL", null),
				new SignatureScenario("SEC10", "[BC] Different dataId but valid signature", "payment-999", "req-abc",
						validSignature, false, "HIGH", null),
				new SignatureScenario("SEC11", "[BC] Different requestId but valid signature", "payment-123",
						"req-xyz", validSignature, false, "HIGH", null));
	}

	@ParameterizedTest(name = "{0}: {1}")
	@MethodSource("signatureValidationScenarios")
	void validateSignature_DDT(SignatureScenario scenario) {
		boolean result = securityService.validateSignature(scenario.dataId(), scenario.requestId(),
				scenario.signatureHeader());

		assertEquals(scenario.expectedResult(), result,
				"Validação de signature deve retornar " + scenario.expectedResult() + " para: " + scenario.description());
	}

	record WebhookSpoofingScenario(String id, String description, String dataId, String requestId,
			String signatureHeader, boolean isValid, String attackType, String securityLevel) {
	}

	static Stream<WebhookSpoofingScenario> webhookSpoofingScenarios() throws Exception {
		String timestamp = String.valueOf(System.currentTimeMillis() / 1000);
		String validSignature = new MercadoPagoSecurityServiceDDTTest().generateValidSignature("payment-123",
				"req-abc", timestamp);
		String oldTimestamp = String.valueOf((System.currentTimeMillis() / 1000) - 3600);
		String oldSignature = new MercadoPagoSecurityServiceDDTTest().generateValidSignature("payment-123", "req-abc",
				oldTimestamp);

		return Stream.of(
				new WebhookSpoofingScenario("SPOOF01", "[CF] Webhook válido", "payment-123", "req-abc", validSignature,
						true, "Legitimate", "LOW"),
				new WebhookSpoofingScenario("SPOOF02", "[SI] Webhook spoofing - payload falso", "fake-payment",
						"req-abc", validSignature, false, "Spoofing", "CRITICAL"),
				new WebhookSpoofingScenario("SPOOF03", "[SA] Replay attack - timestamp antigo", "payment-123",
						"req-abc", oldSignature, false, "Replay", "HIGH"),
				new WebhookSpoofingScenario("SPOOF04", "[SI] Request ID diferente", "payment-123", "different-req",
						validSignature, false, "MITM", "HIGH"));
	}

	@ParameterizedTest(name = "{0}: {1}")
	@MethodSource("webhookSpoofingScenarios")
	void webhookSpoofingProtection_DDT(WebhookSpoofingScenario scenario) {
		boolean result = securityService.validateSignature(scenario.dataId(), scenario.requestId(),
				scenario.signatureHeader());

		assertEquals(scenario.isValid(), result, "Webhook spoofing test: " + scenario.description());
	}

	record DataIdNormalizationScenario(String scenarioId, String description, String securityLevel, String inputDataId,
			String inputRequestId, boolean expectedResult, String expectedErrorType) {
	}

	static Stream<DataIdNormalizationScenario> dataIdNormalizationScenarios() throws Exception {
		String validTimestamp = String.valueOf(System.currentTimeMillis() / 1000);

		String signatureForPureNumeric = new MercadoPagoSecurityServiceDDTTest().generateValidSignature("123456",
				"req-xyz", validTimestamp);
		String signatureForAlphaLower = new MercadoPagoSecurityServiceDDTTest().generateValidSignature("abc123",
				"req-xyz", validTimestamp);
		String signatureForLeadingSpace = new MercadoPagoSecurityServiceDDTTest().generateValidSignature("abc123",
				"req-xyz", validTimestamp);
		String signatureForTrailingSpace = new MercadoPagoSecurityServiceDDTTest().generateValidSignature("abc123",
				"req-xyz", validTimestamp);
		String signatureForUppercase = new MercadoPagoSecurityServiceDDTTest().generateValidSignature("abc123",
				"req-xyz", validTimestamp);
		String signatureForMixedSpace = new MercadoPagoSecurityServiceDDTTest().generateValidSignature("abc123",
				"req-xyz", validTimestamp);
		String signatureForNullByte = new MercadoPagoSecurityServiceDDTTest().generateValidSignature("abc\u0000",
				"req-xyz", validTimestamp);
		String signatureForNewline = new MercadoPagoSecurityServiceDDTTest().generateValidSignature("abc\n123",
				"req-xyz", validTimestamp);
		String signatureForReqIdSpace = new MercadoPagoSecurityServiceDDTTest().generateValidSignature("123456",
				"req-xyz", validTimestamp);

		return Stream.of(
				new DataIdNormalizationScenario("T01", "dataId numérico puro (regressão)", "LOW", "123456", "req-xyz",
						true, null),
				new DataIdNormalizationScenario("T02", "dataId alfanumérico minúsculo", "LOW", "abc123", "req-xyz",
						true, null),
				new DataIdNormalizationScenario("BV01", "dataId com espaço à esquerda", "MEDIUM", " abc123", "req-xyz",
						true, null),
				new DataIdNormalizationScenario("BV02", "dataId com espaço à direita", "MEDIUM", "abc123 ", "req-xyz",
						true, null),
				new DataIdNormalizationScenario("BV03", "dataId UPPERCASE", "MEDIUM", "ABC123", "req-xyz", true,
						null),
				new DataIdNormalizationScenario("BV04", "dataId misto + espaço", "MEDIUM", " AbC123 ", "req-xyz",
						true, null),
				new DataIdNormalizationScenario("SEC01", "dataId com null byte", "HIGH", "abc\u0000", "req-xyz",
						false, "INVALID_CHARACTER"),
				new DataIdNormalizationScenario("SEC02", "dataId com newline", "HIGH", "abc\n123", "req-xyz", false,
						"INVALID_CHARACTER"),
				new DataIdNormalizationScenario("SEC03", "requestId com espaço (proxy artifact)", "MEDIUM", "123456",
						" req-xyz ", true, null));
	}

	@ParameterizedTest(name = "{0}: {1}")
	@MethodSource("dataIdNormalizationScenarios")
	void dataIdNormalization_DDT(DataIdNormalizationScenario scenario) {
		boolean result = securityService.validateSignature(scenario.inputDataId(), scenario.inputRequestId(),
				scenario.securityLevel().equals("HIGH") && scenario.expectedErrorType() != null
						? generateSignatureForScenario(scenario)
						: getSignatureForNormalizationScenario(scenario));

		assertEquals(scenario.expectedResult(), result,
				"dataId normalization test: " + scenario.description());
	}

	private String getSignatureForNormalizationScenario(DataIdNormalizationScenario scenario) {
		try {
			String validTimestamp = String.valueOf(System.currentTimeMillis() / 1000);
			return generateValidSignature(scenario.inputDataId(), scenario.inputRequestId(), validTimestamp);
		} catch (Exception exception) {
			throw new RuntimeException("Failed to generate signature for scenario: " + scenario.scenarioId(), exception);
		}
	}

	private String generateSignatureForScenario(DataIdNormalizationScenario scenario) {
		try {
			String validTimestamp = String.valueOf(System.currentTimeMillis() / 1000);
			return generateValidSignature(scenario.inputDataId(), scenario.inputRequestId(), validTimestamp);
		} catch (Exception exception) {
			throw new RuntimeException("Failed to generate signature for scenario: " + scenario.scenarioId(), exception);
		}
	}
}

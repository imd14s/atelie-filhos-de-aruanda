package com.atelie.ecommerce.infrastructure.service.payment;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Method;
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
import org.springframework.test.web.client.MockRestServiceServer;

/**
 * DDT Tests - Payload Obfuscation (LGPD Compliance) for T06.
 *
 * <p>
 * COVERAGE MATRIX:
 * - T01: phone.number 9 digits → last 2 visible
 * - T02: address.street_name → "***"
 * - T03: address.zip_code → first 5 chars + "-***"
 * - BV01: phone null → no crash, no phone in output
 * - BV02: zip_code with 5 digits only → "01310-***"
 * - BV03: shipments.receiver_address present → all masked
 * - REG01: email still obfuscated (regression)
 * - REG02: identification.number still "***" (regression)
 * - REG03: token still "***" (regression)
 * - SEC01: log does NOT contain raw CPF
 * - SEC02: log does NOT contain full street name
 *
 * <p>
 * SECURITY INVARIANTS:
 * - PII (CPF, phone, address) MUST NOT appear in clear in log output
 * - Obfuscation must not alter the original payload (deep copy)
 */
@RestClientTest(MercadoPagoPaymentDriver.class)
@org.springframework.test.context.ActiveProfiles("test")
class MercadoPagoPaymentDriverObfuscationDDTTest {

	@Autowired
	private MercadoPagoPaymentDriver driver;

	@Autowired
	private MockRestServiceServer server;

	private Method obfuscatePayloadMethod;

	@BeforeEach
	void setUp() throws Exception {
		obfuscatePayloadMethod = MercadoPagoPaymentDriver.class.getDeclaredMethod("obfuscatePayload", Map.class);
		obfuscatePayloadMethod.setAccessible(true);
	}

	@Nested
	@DisplayName("Payload Obfuscation - LGPD Compliance (T06)")
	class ObfuscationTests {

		@ParameterizedTest(name = "{0}")
		@MethodSource("com.atelie.ecommerce.infrastructure.service.payment.MercadoPagoPaymentDriverObfuscationDDTTest#provideObfuscationScenarios")
		@DisplayName("[OBFUSCATION] LGPD Field Masking")
		void obfuscatePayload_ShouldMaskSensitiveFields(ObfuscationScenario scenario) throws Exception {
			String logOutput = (String) obfuscatePayloadMethod.invoke(driver, scenario.inputPayload());

			if (scenario.mustNotContain() != null) {
				for (String forbidden : scenario.mustNotContain()) {
					assertFalse(logOutput.contains(forbidden),
						scenario.scenarioId() + ": log must NOT contain '" + forbidden + "' — got: " + logOutput);
				}
			}

			if (scenario.mustContain() != null) {
				for (String expected : scenario.mustContain()) {
					assertTrue(logOutput.contains(expected),
						scenario.scenarioId() + ": log must contain '" + expected + "' — got: " + logOutput);
				}
			}
		}
	}

	static Stream<ObfuscationScenario> provideObfuscationScenarios() {
		return Stream.of(
			new ObfuscationScenario("T01", "phone.number 9 digits",
				buildPayloadWithPhone("912345678"),
				new String[]{"*******78"}, new String[]{"912345678"}),
			new ObfuscationScenario("T02", "address.street_name masked",
				buildPayloadWithAddress("Rua Augusta", "1234", "01310-100"),
				new String[]{"street_name=***"}, new String[]{"Rua Augusta"}),
			new ObfuscationScenario("T03", "address.zip_code partial mask",
				buildPayloadWithAddress("Rua Augusta", "1234", "01310-100"),
				new String[]{"zip_code=01310-***"}, new String[]{"01310-100"}),
			new ObfuscationScenario("BV01", "phone null — no crash",
				buildPayloadWithPhone(null),
				null, null),
			new ObfuscationScenario("BV02", "zip_code with 5 digits only",
				buildPayloadWithAddress("Rua X", "1", "01310"),
				new String[]{"zip_code=01310-***"}, null),
			new ObfuscationScenario("BV03", "shipments.receiver_address masked",
				buildPayloadWithShipments("Rua das Flores", "567", "01310-200"),
				new String[]{"street_name=***", "zip_code=01310-***"}, new String[]{"Rua das Flores", "01310-200"}),
			new ObfuscationScenario("REG01", "email still obfuscated",
				buildBasicPayload("foo@bar.com", "12345678900", "tok-abc123"),
				new String[]{"foo***m"}, new String[]{"foo@bar.com"}),
			new ObfuscationScenario("REG02", "identification.number still masked",
				buildBasicPayload("test@email.com", "12345678900", "tok-abc123"),
				new String[]{"number=***"}, new String[]{"12345678900"}),
			new ObfuscationScenario("REG03", "token still masked",
				buildBasicPayload("test@email.com", "12345678900", "tok-abc123"),
				new String[]{"token=***"}, new String[]{"tok-abc123"}),
			new ObfuscationScenario("SEC01", "log does NOT contain raw CPF",
				buildBasicPayload("test@email.com", "12345678900", "tok-abc123"),
				null, new String[]{"12345678900"}),
			new ObfuscationScenario("SEC02", "log does NOT contain full street name",
				buildPayloadWithAddress("Rua Augusta Paulista", "1000", "01310-100"),
				null, new String[]{"Rua Augusta Paulista"}));
	}

	record ObfuscationScenario(String scenarioId, String description, Map<String, Object> inputPayload,
		String[] mustContain, String[] mustNotContain) {}

	private static Map<String, Object> buildBasicPayload(String email, String docNumber, String token) {
		Map<String, Object> payload = new HashMap<>();
		payload.put("token", token);
		Map<String, Object> payer = new HashMap<>();
		payer.put("email", email);
		Map<String, Object> ident = new HashMap<>();
		ident.put("type", "CPF");
		ident.put("number", docNumber);
		payer.put("identification", ident);
		payload.put("payer", payer);
		return payload;
	}

	private static Map<String, Object> buildPayloadWithPhone(String phoneNumber) {
		Map<String, Object> payload = new HashMap<>();
		payload.put("token", "tok-test");
		Map<String, Object> payer = new HashMap<>();
		payer.put("email", "test@email.com");
		Map<String, Object> ident = new HashMap<>();
		ident.put("type", "CPF");
		ident.put("number", "12345678900");
		payer.put("identification", ident);
		if (phoneNumber != null) {
			Map<String, Object> phone = new HashMap<>();
			phone.put("area_code", "11");
			phone.put("number", phoneNumber);
			payer.put("phone", phone);
		}
		payload.put("payer", payer);
		return payload;
	}

	private static Map<String, Object> buildPayloadWithAddress(String streetName, String streetNumber, String zipCode) {
		Map<String, Object> payload = new HashMap<>();
		payload.put("token", "tok-test");
		Map<String, Object> payer = new HashMap<>();
		payer.put("email", "test@email.com");
		Map<String, Object> ident = new HashMap<>();
		ident.put("type", "CPF");
		ident.put("number", "12345678900");
		payer.put("identification", ident);
		Map<String, Object> address = new HashMap<>();
		address.put("street_name", streetName);
		address.put("street_number", streetNumber);
		address.put("zip_code", zipCode);
		payer.put("address", address);
		payload.put("payer", payer);
		return payload;
	}

	private static Map<String, Object> buildPayloadWithShipments(String streetName, String streetNumber, String zipCode) {
		Map<String, Object> payload = new HashMap<>();
		payload.put("token", "tok-test");
		Map<String, Object> payer = new HashMap<>();
		payer.put("email", "test@email.com");
		Map<String, Object> ident = new HashMap<>();
		ident.put("type", "CPF");
		ident.put("number", "12345678900");
		payer.put("identification", ident);
		payload.put("payer", payer);
		Map<String, Object> additionalInfo = new HashMap<>();
		Map<String, Object> shipments = new HashMap<>();
		Map<String, Object> receiverAddr = new HashMap<>();
		receiverAddr.put("street_name", streetName);
		receiverAddr.put("street_number", streetNumber);
		receiverAddr.put("zip_code", zipCode);
		shipments.put("receiver_address", receiverAddr);
		additionalInfo.put("shipments", shipments);
		payload.put("additional_info", additionalInfo);
		return payload;
	}
}

package com.atelie.ecommerce.api.webhook;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import com.atelie.ecommerce.api.common.exception.GlobalExceptionHandler;
import com.atelie.ecommerce.application.service.order.OrderService;
import com.atelie.ecommerce.application.service.payment.MercadoPagoSecurityService;
import com.atelie.ecommerce.application.service.payment.MercadoPagoSecurityService.SignatureValidationResult;
import com.atelie.ecommerce.application.service.payment.PaymentService;
import com.atelie.ecommerce.application.service.webhook.WebhookIdempotencyService;
import com.atelie.ecommerce.domain.payment.model.TransactionResult;
import com.fasterxml.jackson.databind.ObjectMapper;

import io.micrometer.core.instrument.MeterRegistry;

@WebMvcTest(WebhookController.class)
@Import(GlobalExceptionHandler.class)
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("test")
@DisplayName("DDT: Webhook de Pagamento Mercado Pago")
class MercadoPagoPaymentWebhookDDTTest {

	private MockMvc mockMvc;

	@MockBean
	private PaymentService paymentService;

	@MockBean
	private MeterRegistry meterRegistry;

	@MockBean
	private OrderService orderService;

	@MockBean
	private MercadoPagoSecurityService securityService;

	@MockBean
	private com.atelie.ecommerce.infrastructure.security.TokenProvider tokenProvider;

	@MockBean
	private com.atelie.ecommerce.infrastructure.security.CustomUserDetailsService userDetailsService;

	@MockBean
	private WebhookIdempotencyService idempotencyService;

	@Autowired
	private WebhookController webhookController;

	@BeforeEach
	void setUp() {
		when(idempotencyService.alreadyProcessed(anyString(), anyString())).thenReturn(false);
		mockMvc = org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup(webhookController)
				.setControllerAdvice(new GlobalExceptionHandler(meterRegistry)).build();
	}

	@Autowired
	private ObjectMapper objectMapper;

	private static final String VALID_SIGNATURE = "ts=1234567890,v1=abc123def456";

	private void setupValidationMock(String dataId, String requestId, boolean hmacVerified, boolean isTrusted) {
		when(securityService.validateSignatureWithFallbacks(any(jakarta.servlet.http.HttpServletRequest.class),
				eq(dataId), any())).thenReturn(new SignatureValidationResult(hmacVerified, isTrusted, requestId));
	}

	@Nested
	@DisplayName("1. Payment Lifecycle Events")
	class PaymentLifecycleEvents {

		@ParameterizedTest(name = "[{index}] {0}")
		@MethodSource("providePaymentCreatedScenarios")
		@DisplayName("payment.created scenarios")
		void paymentCreated_Scenarios(WebhookTestScenario scenario) throws Exception {
			setupMocks(scenario);

			var requestBuilder = post("/api/webhooks/mercadopago").contentType(MediaType.APPLICATION_JSON)
					.content(scenario.payload());

			if (scenario.signatureHeader() != null) {
				requestBuilder.header("x-signature", scenario.signatureHeader());
			}
			if (scenario.requestId() != null) {
				requestBuilder.header("x-request-id", scenario.requestId());
			}

			mockMvc.perform(requestBuilder).andExpect(status().is(scenario.expectedStatus()));

			verifyInteractions(scenario);
		}

		static Stream<Arguments> providePaymentCreatedScenarios() {
			UUID orderId = UUID.randomUUID();
			String validPayload = createPayload("payment.created", "MP-123456", orderId.toString(), true);

			return Stream.of(
					Arguments.of(new WebhookTestScenario("T01: [CF] payment.created - aprovado", "payment.created",
							"MP-123456", orderId.toString(), validPayload, VALID_SIGNATURE, "req-001", true,
							"approved", true, false, false, 200, true)),
					Arguments.of(new WebhookTestScenario("T02: [CF] payment.created - pending", "payment.created",
							"MP-234567", orderId.toString(),
							createPayload("payment.created", "MP-234567", orderId.toString(), true), VALID_SIGNATURE,
							"req-002", true, "pending", false, false, false, 200, false)),
					Arguments.of(new WebhookTestScenario("T03: [CF] payment.updated - rejected", "payment.updated",
							"MP-345678", orderId.toString(),
							createPayload("payment.updated", "MP-345678", orderId.toString(), true), VALID_SIGNATURE,
							"req-003", true, "rejected", false, true, false, 200, true)),
					Arguments.of(new WebhookTestScenario("T04: [CF] payment.updated - pending to approved",
							"payment.updated", "MP-456789", orderId.toString(),
							createPayload("payment.updated", "MP-456789", orderId.toString(), true), VALID_SIGNATURE,
							"req-004", true, "approved", true, false, false, 200, true)),
					Arguments.of(new WebhookTestScenario("T05: [BC] Payment cancelled", "payment.updated",
							"MP-567890", orderId.toString(),
							createPayload("payment.updated", "MP-567890", orderId.toString(), true), VALID_SIGNATURE,
							"req-005", true, "cancelled", false, true, false, 200, true)),
					Arguments.of(new WebhookTestScenario("T06: [BC] Payment refunded", "payment.updated",
							"MP-678901", orderId.toString(),
							createPayload("payment.updated", "MP-678901", orderId.toString(), true), VALID_SIGNATURE,
							"req-006", true, "refunded", false, false, false, 200, false)));
		}
	}

	@Nested
	@DisplayName("2. Security Validation")
	class SecurityValidation {

		@ParameterizedTest(name = "[{index}] {0}")
		@MethodSource("provideSecurityScenarios")
		@DisplayName("Security attack vectors")
		void securityAttacks_Scenarios(WebhookTestScenario scenario) throws Exception {
			setupMocks(scenario);

			var requestBuilder = post("/api/webhooks/mercadopago").contentType(MediaType.APPLICATION_JSON)
					.content(scenario.payload());

			if (scenario.signatureHeader() != null) {
				requestBuilder.header("x-signature", scenario.signatureHeader());
			}
			if (scenario.requestId() != null) {
				requestBuilder.header("x-request-id", scenario.requestId());
			}

			mockMvc.perform(requestBuilder).andExpect(status().is(scenario.expectedStatus()));

			if (!scenario.signatureValid()) {
				verify(orderService, never()).processPaymentNotification(any(), any(), anyString(), anyString());
			}
		}

		static Stream<Arguments> provideSecurityScenarios() {
			UUID orderId = UUID.randomUUID();
			String validPayload = createPayload("payment.created", "MP-SEC-001", orderId.toString(), true);

			return Stream.of(
					Arguments.of(new WebhookTestScenario("S01: [SA] Missing signature header (live_mode=true)",
							"payment.created", "mp-sec-001", orderId.toString(), validPayload, null, "req-sec-001",
							false, null, false, false, false, 200, false)),
					Arguments.of(new WebhookTestScenario("S02: [SA] Invalid signature (HMAC mismatch)",
							"payment.created", "mp-sec-002", orderId.toString(), validPayload,
							"ts=123,v1=invalidhash", "req-sec-002", false, null, false, false, false, 200, false)),
					Arguments.of(new WebhookTestScenario("S03: [SA] Missing request-id header",
							"payment.created", "mp-sec-003", orderId.toString(), validPayload, VALID_SIGNATURE, null,
							false, null, false, false, false, 200, false)),
					Arguments.of(new WebhookTestScenario("S04: [SA] Replay attack - timestamp too old",
							"payment.created", "mp-sec-004", orderId.toString(), validPayload,
							"ts=1000000000,v1=oldhash", "req-sec-004", false, null, false, false, false, 200,
							false)),
					Arguments.of(new WebhookTestScenario("S05: [SA] Webhook spoofing - fake payment ID",
							"payment.created", "fake_payment_id", orderId.toString(),
							createPayload("payment.created", "FAKE_PAYMENT_ID", orderId.toString(), true),
							VALID_SIGNATURE, "req-sec-005", true, "approved", false, false, true, 200, false)),
					Arguments.of(new WebhookTestScenario("S06: [SI] Malformed signature format",
							"payment.created", "mp-sec-006", orderId.toString(), validPayload,
							"invalid-signature-format", "req-sec-006", false, null, false, false, false, 200,
							false)),
					Arguments.of(new WebhookTestScenario("S07: [SI] Signature without ts parameter",
							"payment.created", "mp-sec-007", orderId.toString(), validPayload, "v1=onlyv1hash",
							"req-sec-007", false, null, false, false, false, 200, false)),
					Arguments.of(new WebhookTestScenario("S08: [SI] Signature without v1 parameter",
							"payment.created", "mp-sec-008", orderId.toString(), validPayload, "ts=1234567890",
							"req-sec-008", false, null, false, false, false, 200, false)));
		}
	}

	@Nested
	@DisplayName("3. Test Ping and Zero-Trust Resilience")
	class TestPingAndZeroTrust {

		@ParameterizedTest(name = "[{index}] {0}")
		@MethodSource("provideTestPingScenarios")
		@DisplayName("Test ping and proxy header stripping scenarios")
		void testPing_Scenarios(TestPingScenario scenario) throws Exception {
			when(securityService.validateSignatureWithFallbacks(
					any(jakarta.servlet.http.HttpServletRequest.class), eq(scenario.dataId()), any()))
					.thenReturn(scenario.validationResult());

			if (scenario.validationResult().isTrusted() && scenario.dataId() != null) {
				if (scenario.paymentNotFound()) {
					when(paymentService.findByExternalId(eq(scenario.dataId()), anyBoolean())).thenReturn(null);
				}
			}

			var requestBuilder = post("/api/webhooks/mercadopago").contentType(MediaType.APPLICATION_JSON)
					.content(scenario.payload());

			if (scenario.signatureHeader() != null) {
				requestBuilder.header("x-signature", scenario.signatureHeader());
			}
			if (scenario.requestId() != null) {
				requestBuilder.header("x-request-id", scenario.requestId());
			}

			mockMvc.perform(requestBuilder).andExpect(status().is(scenario.expectedStatus()));
		}

		static Stream<Arguments> provideTestPingScenarios() {
			String testPingPayload = createTestPingPayload();

			return Stream.of(
					Arguments.of(new TestPingScenario("TP01: [BC] Test ping no signature, live_mode=false", "123456",
							testPingPayload, null, null,
							new SignatureValidationResult(false, false, null), false, 200)),
					Arguments.of(new TestPingScenario(
							"TP02: [BC] Proxy stripped x-request-id, HMAC fails but zero-trust fetches payment",
							"mp-zerotrust-001",
							createPayload("payment.created", "MP-ZEROTRUST-001", UUID.randomUUID().toString(), true),
							VALID_SIGNATURE, null, new SignatureValidationResult(false, false, null), false, 200)),
					Arguments.of(new TestPingScenario(
							"TP03: [RES] x-original-request-id used instead of x-request-id",
							"mp-alt-header-001",
							createPayload("payment.created", "MP-ALT-HEADER-001", UUID.randomUUID().toString(), true),
							VALID_SIGNATURE, "req-original-001",
							new SignatureValidationResult(true, true, "req-original-001"), false, 200)));
		}

		record TestPingScenario(String description, String dataId, String payload, String signatureHeader,
				String requestId, SignatureValidationResult validationResult, boolean paymentNotFound,
				int expectedStatus) {
		}
	}

	@Nested
	@DisplayName("4. Payload Validation")
	class PayloadValidation {

		@ParameterizedTest(name = "[{index}] {0}")
		@MethodSource("providePayloadScenarios")
		@DisplayName("Payload edge cases")
		void payloadValidation_Scenarios(WebhookTestScenario scenario) throws Exception {
			setupMocks(scenario);

			var requestBuilder = post("/api/webhooks/mercadopago").contentType(MediaType.APPLICATION_JSON)
					.content(scenario.payload());

			if (scenario.signatureHeader() != null) {
				requestBuilder.header("x-signature", scenario.signatureHeader());
			}
			if (scenario.requestId() != null) {
				requestBuilder.header("x-request-id", scenario.requestId());
			}

			mockMvc.perform(requestBuilder).andExpect(status().is(scenario.expectedStatus()));
		}

		static Stream<Arguments> providePayloadScenarios() {
			UUID orderId = UUID.randomUUID();

			return Stream.of(
					Arguments.of(new WebhookTestScenario("P01: [BC] Empty data.id", "payment.created", null,
							orderId.toString(), "{\"action\":\"payment.created\",\"data\":{}}", VALID_SIGNATURE,
							"req-payload-001", true, null, false, false, false, 200, false)),
					Arguments.of(new WebhookTestScenario("P02: [BC] Missing external_reference", "payment.created",
							"mp-payload-002", null, createPayloadWithoutRef("MP-PAYLOAD-002"), VALID_SIGNATURE,
							"req-payload-002", true, "approved", true, false, false, 200, false)),
					Arguments.of(new WebhookTestScenario("P03: [SI] Invalid JSON payload (form-encoded fallback)",
							"payment.created", null, orderId.toString(), "NOT_A_VALID_JSON{]", VALID_SIGNATURE,
							"req-payload-003", true, null, false, false, false, 200, false)),
					Arguments.of(new WebhookTestScenario("P04: [BC] Payment not found in gateway", "payment.created",
							"mp-not-found", orderId.toString(),
							createPayload("payment.created", "MP-NOT-FOUND", orderId.toString(), true),
							VALID_SIGNATURE, "req-payload-004", true, null, false, false, true, 200, false)),
					Arguments.of(new WebhookTestScenario("P05: [BC] Sandbox mode (live_mode=false)",
							"payment.created", "mp-sandbox", orderId.toString(),
							createPayload("payment.created", "MP-SANDBOX", orderId.toString(), false), VALID_SIGNATURE,
							"req-payload-005", true, "approved", true, false, false, 200, true)),
					Arguments.of(new WebhookTestScenario("P06: [SI] XSS attempt in payment ID", "payment.created",
							null, orderId.toString(),
							createPayload("payment.created", "<script>alert('xss')</script>", orderId.toString(),
									true),
							VALID_SIGNATURE, "req-payload-006", true, null, false, false, false, 200, false)),
					Arguments.of(new WebhookTestScenario("P07: [SI] SQL injection attempt in reference",
							"payment.created", "mp-sql", null,
							createPayload("payment.created", "MP-SQL", "'; DROP TABLE orders; --", true),
							VALID_SIGNATURE, "req-payload-007", true, null, false, false, false, 200, false)));
		}
	}

	@Nested
	@DisplayName("5. Business Flow Validation")
	class BusinessFlowValidation {

		@ParameterizedTest(name = "[{index}] {0}")
		@MethodSource("provideBusinessScenarios")
		@DisplayName("Business rule enforcement")
		void businessFlow_Scenarios(WebhookTestScenario scenario) throws Exception {
			setupMocks(scenario);

			var requestBuilder = post("/api/webhooks/mercadopago").contentType(MediaType.APPLICATION_JSON)
					.content(scenario.payload());

			if (scenario.signatureHeader() != null) {
				requestBuilder.header("x-signature", scenario.signatureHeader());
			}
			if (scenario.requestId() != null) {
				requestBuilder.header("x-request-id", scenario.requestId());
			}

			mockMvc.perform(requestBuilder).andExpect(status().is(scenario.expectedStatus()));

			if (scenario.verifyOrderProcessing()) {
				verify(orderService, atLeastOnce()).processPaymentNotification(any(UUID.class), any(BigDecimal.class),
						anyString(), anyString());
			}
		}

		static Stream<Arguments> provideBusinessScenarios() {
			UUID orderId = UUID.randomUUID();

			return Stream.of(
					Arguments.of(new WebhookTestScenario("B01: [BC] Payment approved - correct amount",
							"payment.created", "mp-biz-001", orderId.toString(),
							createPayload("payment.created", "MP-BIZ-001", orderId.toString(), true), VALID_SIGNATURE,
							"req-biz-001", true, "approved", true, false, false, 200, true)),
					Arguments.of(new WebhookTestScenario("B02: [BC] Payment rejected triggers cancellation",
							"payment.created", "mp-biz-003", orderId.toString(),
							createPayload("payment.created", "MP-BIZ-003", orderId.toString(), true), VALID_SIGNATURE,
							"req-biz-003", true, "rejected", false, true, false, 200, true)),
					Arguments.of(new WebhookTestScenario("B03: [BC] Payment with chargeback", "payment.updated",
							"mp-biz-004", orderId.toString(),
							createPayload("payment.updated", "MP-BIZ-004", orderId.toString(), true), VALID_SIGNATURE,
							"req-biz-004", true, "charged_back", false, false, false, 200, false)),
					Arguments.of(new WebhookTestScenario("B04: [BC] Payment in mediation", "payment.updated",
							"mp-biz-005", orderId.toString(),
							createPayload("payment.updated", "MP-BIZ-005", orderId.toString(), true), VALID_SIGNATURE,
							"req-biz-005", true, "in_mediation", false, false, false, 200, false)));
		}
	}

	@Nested
	@DisplayName("6. IPN Form-Encoded Payload")
	class IpnFormEncodedPayload {

		@ParameterizedTest(name = "[{index}] {0}")
		@MethodSource("provideIpnFormEncodedScenarios")
		@DisplayName("IPN form-encoded scenarios")
		void ipnFormEncoded_Scenarios(IpnFormScenario scenario) throws Exception {
			when(securityService.validateSignatureWithFallbacks(
					any(jakarta.servlet.http.HttpServletRequest.class), eq(scenario.expectedDataId()), any()))
					.thenReturn(new SignatureValidationResult(scenario.signatureValid(), scenario.signatureValid(),
							scenario.requestId()));

			if (scenario.signatureValid() && scenario.expectedDataId() != null && scenario.expectedStatus() == 200) {
				if (scenario.paymentNotFound()) {
					when(paymentService.findByExternalId(eq(scenario.expectedDataId()), anyBoolean())).thenReturn(null);
				}
			}

			var requestBuilder = post("/api/webhooks/mercadopago").contentType(scenario.contentType())
					.content(scenario.payload());

			if (scenario.signatureHeader() != null) {
				requestBuilder.header("x-signature", scenario.signatureHeader());
			}
			if (scenario.requestId() != null) {
				requestBuilder.header("x-request-id", scenario.requestId());
			}

			mockMvc.perform(requestBuilder).andExpect(status().is(scenario.expectedStatus()));

			if (!scenario.signatureValid()) {
				verify(orderService, never()).processPaymentNotification(any(), any(), anyString(), anyString());
			}
		}

		static Stream<Arguments> provideIpnFormEncodedScenarios() {
			return Stream.of(
					Arguments.of(new IpnFormScenario("T01", "JSON V2 {data:{id:123}} (regressão)", "LOW",
							"{\"action\":\"payment.created\",\"data\":{\"id\":\"123\"},\"live_mode\":true}",
							MediaType.APPLICATION_JSON, "123", VALID_SIGNATURE, "req-ipn-001", true, false, 200)),
					Arguments.of(new IpnFormScenario("T02", "IPN form id=456&topic=payment", "LOW",
							"id=456&topic=payment", MediaType.APPLICATION_FORM_URLENCODED, "456", VALID_SIGNATURE,
							"req-ipn-002", true, false, 200)),
					Arguments.of(new IpnFormScenario("BV01", "IPN com query string mista (topic=payment&id=789)",
							"MEDIUM", "topic=payment&id=789", MediaType.APPLICATION_FORM_URLENCODED, "789",
							VALID_SIGNATURE, "req-ipn-003", true, false, 200)),
					Arguments.of(new IpnFormScenario("BV02", "Payload vazio (whitespace)", "MEDIUM", " ",
							MediaType.TEXT_PLAIN, null, VALID_SIGNATURE, "req-ipn-004", true, false, 200)),
					Arguments.of(new IpnFormScenario("BV03", "JSON malformado (form-encoded fallback)", "MEDIUM",
							"{not-json", MediaType.APPLICATION_JSON, null, VALID_SIGNATURE, "req-ipn-005", true,
							false, 200)),
					Arguments.of(new IpnFormScenario("SEC01", "Form com id=<script>alert(1)</script>", "HIGH",
							"id=<script>alert(1)</script>&topic=payment", MediaType.APPLICATION_FORM_URLENCODED,
							"<script>alert(1)</script>", VALID_SIGNATURE, "req-ipn-006", true, true, 200)),
					Arguments.of(new IpnFormScenario("SEC02", "Form com null byte no id", "HIGH",
							"id=abc%00&topic=payment", MediaType.APPLICATION_FORM_URLENCODED, null, VALID_SIGNATURE,
							"req-ipn-007", true, false, 200)),
					Arguments.of(new IpnFormScenario("SEC03", "Form sem id= (só topic)", "MEDIUM", "topic=payment",
							MediaType.APPLICATION_FORM_URLENCODED, null, VALID_SIGNATURE, "req-ipn-008", true, false,
							200)));
		}

		record IpnFormScenario(String scenarioId, String description, String securityLevel, String payload,
				MediaType contentType, String expectedDataId, String signatureHeader, String requestId,
				boolean signatureValid, boolean paymentNotFound, int expectedStatus) {
		}
	}

	private void setupMocks(WebhookTestScenario scenario) {
		String normalizedPaymentId = scenario.paymentId() != null ? scenario.paymentId().trim().toLowerCase() : null;

		when(securityService.validateSignatureWithFallbacks(any(jakarta.servlet.http.HttpServletRequest.class),
				any(), any())).thenReturn(
						new SignatureValidationResult(scenario.signatureValid(), scenario.signatureValid(),
								scenario.requestId()));

		if (scenario.signatureValid() && normalizedPaymentId != null) {
			if (scenario.paymentNotFound()) {
				when(paymentService.findByExternalId(eq(normalizedPaymentId), anyBoolean())).thenReturn(null);
			} else if (scenario.paymentStatus() != null) {
				TransactionResult result = createTransactionResult(scenario);
				when(paymentService.findByExternalId(eq(normalizedPaymentId), anyBoolean())).thenReturn(result);
			}
		}
	}

	private void verifyInteractions(WebhookTestScenario scenario) {
		String normalizedPaymentId = scenario.paymentId() != null ? scenario.paymentId().trim().toLowerCase() : null;
		if (scenario.shouldProcessOrder() && scenario.paymentStatus() != null) {
			if ("approved".equalsIgnoreCase(scenario.paymentStatus())) {
				verify(orderService, atLeastOnce()).processPaymentNotification(any(UUID.class), any(BigDecimal.class),
						eq("approved"), eq(normalizedPaymentId));
			} else if ("rejected".equalsIgnoreCase(scenario.paymentStatus())
					|| "cancelled".equalsIgnoreCase(scenario.paymentStatus())) {
				verify(orderService, atLeastOnce()).processPaymentNotification(any(UUID.class), any(BigDecimal.class),
						anyString(), eq(normalizedPaymentId));
			}
		}
	}

	private TransactionResult createTransactionResult(WebhookTestScenario scenario) {
		return TransactionResult.builder().externalId(scenario.paymentId()).status(scenario.paymentStatus())
				.externalReference(scenario.orderId()).amount(new BigDecimal("150.00")).error(false)
				.rawPayload(new HashMap<>()).build();
	}

	private static String createPayload(String action, String paymentId, String externalRef, boolean liveMode) {
		Map<String, Object> payload = new HashMap<>();
		payload.put("action", action);
		payload.put("live_mode", liveMode);

		Map<String, Object> data = new HashMap<>();
		data.put("id", paymentId);
		payload.put("data", data);

		if (externalRef != null) {
			payload.put("external_reference", externalRef);
		}

		try {
			return new ObjectMapper().writeValueAsString(payload);
		} catch (Exception e) {
			return "{}";
		}
	}

	private static String createPayloadWithoutRef(String paymentId) {
		Map<String, Object> payload = new HashMap<>();
		payload.put("action", "payment.created");
		payload.put("live_mode", true);

		Map<String, Object> data = new HashMap<>();
		data.put("id", paymentId);
		payload.put("data", data);

		try {
			return new ObjectMapper().writeValueAsString(payload);
		} catch (Exception e) {
			return "{}";
		}
	}

	private static String createTestPingPayload() {
		Map<String, Object> payload = new HashMap<>();
		payload.put("action", "payment.updated");
		payload.put("live_mode", false);
		payload.put("type", "payment");
		payload.put("user_id", 53072959);

		Map<String, Object> data = new HashMap<>();
		data.put("id", "123456");
		payload.put("data", data);

		try {
			return new ObjectMapper().writeValueAsString(payload);
		} catch (Exception e) {
			return "{}";
		}
	}

	record WebhookTestScenario(String description, String action, String paymentId, String orderId, String payload,
			String signatureHeader, String requestId, boolean signatureValid, String paymentStatus,
			boolean shouldProcessOrder, boolean shouldCancelOrder, boolean paymentNotFound, int expectedStatus,
			boolean verifyOrderProcessing) {
	}
}

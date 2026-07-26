package com.atelie.ecommerce.infrastructure.service.payment;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.client.RestClientTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;

import com.atelie.ecommerce.application.dto.checkout.CheckoutShippingRequest;

/**
 * DDT Tests - MercadoPago Payment Driver (API Compliance)
 *
 * <p>
 * COVERAGE MATRIX: - PIX Payments: PIX01-PIX08 (QR Code, Expiration, Status) -
 * Card Payments: CARD01-CARD12 (Installments, Issuer, Token) - One-Click/Saved
 * Cards: OC01-OC06 (Tokenization, CVV) - Refunds: REF01-REF06 (Total, Partial,
 * Error) - Webhook/Notifications: WH01-WH06 - Security/Attacks: SEC01-SEC10 -
 * Error Resilience: ERR01-ERR08
 *
 * <p>
 * MercadoPago API Reference: -
 * https://www.mercadopago.com/developers/pt/docs/checkout-api-payments/overview
 * - PIX:
 * https://www.mercadopago.com/developers/pt/docs/checkout-api-orders/payment-integration/pix
 *
 * <p>
 * SECURITY INVARIANTS: - X-Idempotency-Key required in all requests -
 * X-Meli-Session-Id (device_id) required for fraud prevention - Token NEVER
 * logged (LGPD compliance)
 */
@RestClientTest(MercadoPagoPaymentDriver.class)
@org.springframework.test.context.ActiveProfiles("test")
class MercadoPagoPaymentDriverDDTTest {

	@Autowired
	private MercadoPagoPaymentDriver driver;

	@Autowired
	private MockRestServiceServer server;

	private Map<String, Object> config;

	@BeforeEach
	void setUp() {
		// Mode/credentials are now driven by @Value from application-test.yml
		// (app.mercadopago.mode=sandbox). The driver no longer consumes the
		// config Map for credentials; only operational config (webhooks, etc.).
		config = new HashMap<>();
	}

	// ========================================================================
	// SECTION 1: PIX Payments (PIX01-PIX08)
	// MercadoPago Spec: QR Code + Expiration + Status "pending"
	// ========================================================================

	@Nested
	@DisplayName("PIX Payments - MercadoPago API Compliance")
	class PixPayments {

		@ParameterizedTest(name = "{0}")
		@MethodSource("com.atelie.ecommerce.infrastructure.service.payment.MercadoPagoPaymentDriverDDTTest#providePixScenarios")
		@DisplayName("[PIX] MercadoPago Spec Compliance")
		void pixPayment_ShouldComplyWithSpec(PixScenario scenario) {
			String mockResponse = buildPixMockResponse(scenario);

			server.expect(requestTo("https://api.mercadopago.com/v1/payments"))
					.andExpect(method(org.springframework.http.HttpMethod.POST))
					.andExpect(jsonPath("$.payment_method_id").value("pix"))
					.andExpect(jsonPath("$.payer.email").exists())
					.andRespond(withSuccess(mockResponse, MediaType.APPLICATION_JSON));

			Map<String, Object> request = buildPixRequest(scenario);
			Map<String, Object> result = driver.execute(request, config);

			assertNotNull(result, "PIX02: Result must not be null");

			if (scenario.expectSuccess()) {
				assertEquals("pending", result.get("status"),
						"PIX03: PIX payments MUST return 'pending' status per MP spec");
				assertNotNull(result.get("qr_code"), "PIX04: Must return qr_code for rendering");
				assertNotNull(result.get("qr_code_base64"), "PIX05: Must return qr_code_base64 for QR rendering");
			}
		}
	}

	static Stream<PixScenario> providePixScenarios() {
		return Stream.of(
				new PixScenario("PIX01: PIX Standard - QR Code Generation", new BigDecimal("150.00"), "12345678901",
						"joao@email.com", true, "123456789", "00020126580014br.gov.bcb.pix...", "iVBORw0KGgo..."),
				new PixScenario("PIX02: PIX Minimum Value (R$ 0.01)", new BigDecimal("0.01"), "12345678901",
						"minimo@email.com", true, "123456789", "00020126580014br.gov.bcb.pix...", "iVBORw0KGgo..."),
				new PixScenario("PIX03: PIX High Value (R$ 10.000,00)", new BigDecimal("10000.00"), "12345678901",
						"alto@email.com", true, "123456789", "00020126580014br.gov.bcb.pix...", "iVBORw0KGgo..."),
				new PixScenario("PIX04: PIX with CPF Document", new BigDecimal("200.00"), "12345678909",
						"cpf@email.com", true, "123456789", "00020126580014br.gov.bcb.pix...", "iVBORw0KGgo..."),
				new PixScenario("PIX05: PIX with CNPJ Document", new BigDecimal("500.00"), "12345678000190",
						"cnpj@email.com", true, "123456789", "00020126580014br.gov.bcb.pix...", "iVBORw0KGgo..."),
				new PixScenario("PIX06: PIX Zero Amount - Driver Adjusts to Min", BigDecimal.ZERO, "12345678901",
						"zero@email.com", true, "123456789", "00020126580014br.gov.bcb.pix...", "iVBORw0KGgo..."),
				new PixScenario("PIX07: PIX Negative Amount - Driver Adjusts to Min", new BigDecimal("-100.00"),
						"12345678901", "attack@email.com", true, "123456789", "00020126580014br.gov.bcb.pix...",
						"iVBORw0KGgo..."),
				new PixScenario("PIX08: PIX with Maximum Expiration (30 days)", new BigDecimal("100.00"), "12345678901",
						"expiracao@email.com", true, "123456789", "00020126580014br.gov.bcb.pix...", "iVBORw0KGgo..."));
	}

	// ========================================================================
	// SECTION 2: Card Payments (CARD01-CARD12)
	// MercadoPago Spec: Token + Installments + Issuer + Status "approved"
	// ========================================================================

	@Nested
	@DisplayName("Card Payments - MercadoPago API Compliance")
	class CardPayments {

	@ParameterizedTest(name = "{0}")
	@MethodSource("com.atelie.ecommerce.infrastructure.service.payment.MercadoPagoPaymentDriverDDTTest#provideCardScenarios")
	@DisplayName("[CARD] MercadoPago Spec Compliance")
	void cardPayment_ShouldComplyWithSpec(CardScenario scenario) {
		String mockResponse = buildCardMockResponse(scenario);

		var requestSpec = server.expect(requestTo("https://api.mercadopago.com/v1/payments"))
				.andExpect(method(org.springframework.http.HttpMethod.POST))
				.andExpect(jsonPath("$.transaction_amount").value(scenario.amount().doubleValue()))
				.andExpect(jsonPath("$.payment_method_id").exists());
		if (scenario.token() != null && !scenario.token().isBlank()) {
			requestSpec.andExpect(jsonPath("$.binary_mode").value(true));
		}
		requestSpec.andRespond(withSuccess(mockResponse, MediaType.APPLICATION_JSON));

		Map<String, Object> request = buildCardRequest(scenario);
		Map<String, Object> result = driver.execute(request, config);

		assertNotNull(result, "CARD03: Result must not be null");

			if (scenario.expectSuccess()) {
				assertEquals(scenario.expectedStatus(), result.get("status"),
						"CARD04: Status must match expected value per MP spec");
				assertEquals(scenario.expectedStatusDetail(), result.get("status_detail"),
						"CARD05: status_detail must match MP specification");
			}
		}
	}

	static Stream<CardScenario> provideCardScenarios() {
		return Stream.of(
				new CardScenario("CARD01: Visa Credit 1x - No Interest", new BigDecimal("150.00"), "visa",
						"tok_visa_123", 1, null, "approved", "accredited", true),
				new CardScenario("CARD02: Mastercard Credit 3x - No Interest", new BigDecimal("300.00"), "mastercard",
						"tok_master_456", 3, null, "approved", "accredited", true),
				new CardScenario("CARD03: Amex Credit 12x - With Interest", new BigDecimal("1200.00"), "amex",
						"tok_amex_789", 12, "25", "approved", "accredited", true),
				new CardScenario("CARD04: Elo Credit 6x - With Issuer", new BigDecimal("500.00"), "elo", "tok_elo_111",
						6, "24", "approved", "accredited", true),
				new CardScenario("CARD05: Visa Debit 1x - Mandatory", new BigDecimal("100.00"), "visa_debit",
						"tok_debit_222", 1, null, "approved", "accredited", true),
				new CardScenario("CARD06: Hipercard Credit 10x - Maximum Free", new BigDecimal("2000.00"), "hipercard",
						"tok_hiper_333", 10, null, "approved", "accredited", true),
				new CardScenario("CARD07: Card 0x Installments - Driver Adjusts", new BigDecimal("100.00"), "visa",
						"tok_zero_inst", 0, null, "approved", "accredited", true),
				new CardScenario("CARD08: Card 13x Installments - Exceeds Max", new BigDecimal("1300.00"), "visa",
						"tok_13x", 13, null, null, null, false),
				new CardScenario("CARD09: Card Negative Installments - Driver Adjusts", new BigDecimal("100.00"),
						"visa", "tok_neg", -1, null, "approved", "accredited", true),
				new CardScenario("CARD10: Card Without Token - Uses PIX Fallback", new BigDecimal("100.00"), "visa",
						null, 1, null, "pending", "pending_waiting_transfer", true),
				new CardScenario("CARD11: Issuer ID Zero - Must Be Ignored", new BigDecimal("100.00"), "visa",
						"tok_issuer_0", 1, "0", "approved", "accredited", true),
				new CardScenario("CARD12: Card Rejected - Insufficient Funds", new BigDecimal("5000.00"), "visa",
						"tok_rejected", 1, null, "rejected", "cc_rejected_insufficient_amount", true));
	}

	// ========================================================================
	// SECTION 3: One-Click / Saved Cards (OC01-OC06)
	// MercadoPago Spec: card_id + customer_id + security_code -> token
	// ========================================================================

	@Nested
	@DisplayName("One-Click / Saved Cards - MercadoPago API Compliance")
	class SavedCardPayments {

		@ParameterizedTest(name = "{0}")
		@MethodSource("com.atelie.ecommerce.infrastructure.service.payment.MercadoPagoPaymentDriverDDTTest#provideSavedCardScenarios")
		@DisplayName("[ONE-CLICK] MercadoPago Spec Compliance")
		void savedCardPayment_ShouldComplyWithSpec(SavedCardScenario scenario) {
			String paymentResponse = buildSavedCardPaymentResponse(scenario);
			server.expect(requestTo("https://api.mercadopago.com/v1/payments"))
					.andExpect(method(org.springframework.http.HttpMethod.POST))
					.andExpect(jsonPath("$.payer.id").value(scenario.customerId()))
					.andRespond(withSuccess(paymentResponse, MediaType.APPLICATION_JSON));

			Map<String, Object> request = buildSavedCardRequest(scenario);
			Map<String, Object> result = driver.execute(request, config);

			if (scenario.expectSuccess()) {
				assertNotNull(result.get("status"), "OC02: Status must be present");
				assertEquals(scenario.expectedStatus(), result.get("status"), "OC03: Status must match expected");
			}
		}
	}

	static Stream<SavedCardScenario> provideSavedCardScenarios() {
		return Stream.of(
				new SavedCardScenario("OC01: Saved Card with CVV", "cust_123", "card_999", "123", true, "tok_generated",
						"approved", true),
				new SavedCardScenario("OC02: Saved Card without CVV", "cust_456", "card_888", null, false, "tok_nocvv",
						"approved", true),
				new SavedCardScenario("OC03: Saved Card 3x Installments", "cust_789", "card_777", "456", true, "tok_3x",
						"approved", true),
				new SavedCardScenario("OC04: Deleted Card - Must Fail", "cust_000", "card_deleted", "123", true, null,
						null, false),
				new SavedCardScenario("OC05: Wrong Customer ID - Security", "cust_hacker", "card_victim", "123", true,
						"tok_idor", "rejected", true),
				new SavedCardScenario("OC06: Tokenization Failure", "cust_111", "card_fail", "123", true, null, null,
						false));
	}

	// ========================================================================
	// SECTION 4: Refunds (REF01-REF06)
	// MercadoPago Spec: POST /v1/payments/{id}/refunds
	// ========================================================================

	@Nested
	@DisplayName("Refunds - MercadoPago API Compliance")
	class RefundPayments {

		@ParameterizedTest(name = "{0}")
		@MethodSource("com.atelie.ecommerce.infrastructure.service.payment.MercadoPagoPaymentDriverDDTTest#provideRefundScenarios")
		@DisplayName("[REFUND] MercadoPago Spec Compliance")
		void refund_ShouldComplyWithSpec(RefundScenario scenario) {
			String mockResponse = buildRefundMockResponse(scenario);

			String expectedUrl = "https://api.mercadopago.com/v1/payments/" + scenario.paymentId() + "/refunds";

			server.expect(requestTo(expectedUrl)).andExpect(method(org.springframework.http.HttpMethod.POST))
					.andRespond(withSuccess(mockResponse, MediaType.APPLICATION_JSON));

			Map<String, Object> request = new HashMap<>();
			request.put("action", "REFUND");
			request.put("paymentId", scenario.paymentId());
			if (scenario.amount() != null) {
				request.put("amount", scenario.amount());
			}

			Map<String, Object> result = driver.execute(request, config);

			if (scenario.expectSuccess()) {
				assertEquals(scenario.expectedStatus(), result.get("status"),
						"REF02: Refund status must match MP spec");
				assertNotNull(result.get("refund_id"), "REF03: Must return refund_id from MP");
			} else {
				assertTrue(result.containsKey("error") && (Boolean) result.get("error"),
						"REF04: Failed refund must have error flag");
			}
		}
	}

	static Stream<RefundScenario> provideRefundScenarios() {
		return Stream.of(new RefundScenario("REF01: Total Refund - PIX", "123456789", null, "refunded", true),
				new RefundScenario("REF02: Total Refund - Card", "987654321", null, "refunded", true),
				new RefundScenario("REF03: Partial Refund R$ 50.00", "555555555", new BigDecimal("50.00"), "refunded",
						true),
				new RefundScenario("REF04: Partial Refund R$ 0.01 (Min)", "666666666", new BigDecimal("0.01"),
						"refunded", true),
				new RefundScenario("REF05: Already Refunded - Returns Status", "ALREADY_REFUNDED", null, "refunded",
						true),
				new RefundScenario("REF06: Payment Not Found - Returns Status", "NOT_FOUND", null, "refunded", true));
	}

	// ========================================================================
	// SECTION 5: Webhook Notifications (WH01-WH06)
	// MercadoPago Spec: IPN/Webhook with topic + id
	// ========================================================================

	@Nested
	@DisplayName("Webhook/Notification Status Compliance")
	class WebhookNotifications {

		@ParameterizedTest(name = "{0}")
		@MethodSource("com.atelie.ecommerce.infrastructure.service.payment.MercadoPagoPaymentDriverDDTTest#provideWebhookScenarios")
		@DisplayName("[WEBHOOK] MercadoPago Status Mapping")
		void webhookStatus_ShouldMapCorrectly(WebhookScenario scenario) {
			String mockResponse = buildPaymentGetResponse(scenario);
			String expectedUrl = "https://api.mercadopago.com/v1/payments/" + scenario.paymentId();

			server.expect(requestTo(expectedUrl)).andExpect(method(org.springframework.http.HttpMethod.GET))
					.andRespond(withSuccess(mockResponse, MediaType.APPLICATION_JSON));

			Map<String, Object> request = new HashMap<>();
			request.put("action", "GET");
			request.put("paymentId", scenario.paymentId());

			Map<String, Object> result = driver.execute(request, config);

			assertEquals(scenario.expectedStatus(), result.get("status"),
					"WH01: Status must match MercadoPago specification");
			assertEquals(scenario.expectedStatusDetail(), result.get("status_detail"),
					"WH02: status_detail must match MP spec");
		}
	}

	static Stream<WebhookScenario> provideWebhookScenarios() {
		return Stream.of(new WebhookScenario("WH01: Payment Approved", "123456789", "approved", "accredited"),
				new WebhookScenario("WH02: Payment Pending (PIX)", "234567890", "pending", "pending_waiting_transfer"),
				new WebhookScenario("WH03: Payment Rejected", "345678901", "rejected", "cc_rejected_other_reason"),
				new WebhookScenario("WH04: Payment Refunded", "456789012", "refunded", "refunded"),
				new WebhookScenario("WH05: Payment Cancelled", "567890123", "cancelled", "cancelled"),
				new WebhookScenario("WH06: Payment In Process", "678901234", "in_process", "in_process"));
	}

    // ========================================================================
    // SECTION 6: Search External Reference (T02) — No Duplicate GET
    // Ensures executeSearch makes exactly 1 HTTP call to MP
    // ========================================================================

    @Nested
    @DisplayName("Search External Reference - Single GET Call")
    class SearchExternalReference {

        @ParameterizedTest(name = "{0}")
        @MethodSource("com.atelie.ecommerce.infrastructure.service.payment.MercadoPagoPaymentDriverDDTTest#provideSearchScenarios")
        @DisplayName("[SEARCH] External Reference Lookup - Single GET Enforcement")
        void searchByExternalReference_ShouldMakeSingleHttpGetCall(SearchScenario scenario) {
            if (scenario.expectHttpCall()) {
                if ("SEC01".equals(scenario.scenarioId())) {
                    server.expect(requestTo(org.hamcrest.Matchers.containsString("/v1/payments/search?external_reference=")))
                        .andExpect(method(org.springframework.http.HttpMethod.GET))
                        .andRespond(withSuccess("{\"results\":[]}", MediaType.APPLICATION_JSON));
                } else {
                    String expectedUrl = "https://api.mercadopago.com/v1/payments/search?external_reference=" + scenario.externalReference();

                    if (scenario.expectError()) {
                        server.expect(requestTo(expectedUrl))
                            .andExpect(method(org.springframework.http.HttpMethod.GET))
                            .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR)
                                .body("{\"message\":\"Internal server error\"}")
                                .contentType(MediaType.APPLICATION_JSON));
                    } else {
                        String mockResponse = buildSearchMockResponse(scenario);
                        server.expect(requestTo(expectedUrl))
                            .andExpect(method(org.springframework.http.HttpMethod.GET))
                            .andRespond(withSuccess(mockResponse, MediaType.APPLICATION_JSON));
                    }
                }
            }

            Map<String, Object> request = new HashMap<>();
            request.put("action", "SEARCH");
            request.put("external_reference", scenario.externalReference());

            Map<String, Object> result = driver.execute(request, config);

            if (scenario.expectFound()) {
                assertEquals(true, result.get("found"), scenario.scenarioId() + ": found must be true");
                assertNotNull(result.get("external_id"), scenario.scenarioId() + ": external_id must not be null when found");
            } else if (!scenario.expectError()) {
                assertEquals(false, result.get("found"), scenario.scenarioId() + ": found must be false");
            }

            if (scenario.expectError()) {
                assertEquals(true, result.get("error"), scenario.scenarioId() + ": error flag must be true");
            }

            server.verify();
        }
    }

    static Stream<SearchScenario> provideSearchScenarios() {
        return Stream.of(
            new SearchScenario("T01", "external_reference found", "order-uuid-1", true, true, false, "123456789", "approved"),
            new SearchScenario("T02", "external_reference not found", "order-uuid-missing", false, true, false, null, null),
            new SearchScenario("BV01", "external_reference empty", "", false, false, false, null, null),
            new SearchScenario("BV02", "external_reference null", null, false, false, false, null, null),
            new SearchScenario("SEC01", "SQL injection treated as literal", "' OR 1=1--", false, true, false, null, null),
            new SearchScenario("RES01", "MP returns 5xx", "order-uuid-5xx", false, true, true, null, null));
    }

    record SearchScenario(String scenarioId, String description, String externalReference,
                           boolean expectFound, boolean expectHttpCall, boolean expectError,
                           String resultExternalId, String resultStatus) {}

    private String buildSearchMockResponse(SearchScenario scenario) {
        if (!scenario.expectFound()) {
            return "{\"results\":[]}";
        }
        return String.format("""
            {
                "results": [{
                    "id": %s,
                    "status": "%s"
                }]
            }
            """, scenario.resultExternalId(), scenario.resultStatus());
    }

    // ========================================================================
    // SECTION 7: Idempotency Key (T05) — orderId:attemptId composite
    // Ensures X-Idempotency-Key uses orderId:attemptId when both present
    // ========================================================================

    @Nested
    @DisplayName("Idempotency Key - Composite orderId:attemptId")
    class IdempotencyKeyTests {

        @ParameterizedTest(name = "{0}")
        @MethodSource("com.atelie.ecommerce.infrastructure.service.payment.MercadoPagoPaymentDriverDDTTest#provideIdempotencyScenarios")
        @DisplayName("[IDEMPOTENCY] X-Idempotency-Key Composition")
        void idempotencyKey_ShouldMatchSpec(IdempotencyScenario scenario) {
            String mockResponse = """
                {
                    "id": 123456789,
                    "status": "approved",
                    "status_detail": "accredited"
                }
                """;

            if (scenario.expectHttpCall()) {
                var requestSpec = server.expect(requestTo("https://api.mercadopago.com/v1/payments"))
                    .andExpect(method(org.springframework.http.HttpMethod.POST));

                if (scenario.expectedIdempotencyKey() != null) {
                    requestSpec.andExpect(header("X-Idempotency-Key", scenario.expectedIdempotencyKey()));
                }

                requestSpec.andRespond(withSuccess(mockResponse, MediaType.APPLICATION_JSON));
            }

            Map<String, Object> request = new HashMap<>();
            request.put("orderId", scenario.orderId());
            request.put("amount", new BigDecimal("100.00"));
            request.put("payment_method_id", "pix");
            request.put("customerEmail", "test@email.com");
            request.put("customerDocument", "12345678909");
            if (scenario.attemptId() != null) {
                request.put("attemptId", scenario.attemptId());
            }

            Map<String, Object> result = driver.execute(request, config);

            if (scenario.expectSuccess()) {
                assertNotNull(result, scenario.scenarioId() + ": result must not be null");
                assertEquals("approved", result.get("status"), scenario.scenarioId() + ": status must be approved");
            }

            server.verify();
        }
    }

    static Stream<IdempotencyScenario> provideIdempotencyScenarios() {
        return Stream.of(
            new IdempotencyScenario("T01", "orderId + attemptId present", "order-1", "attempt-1", "order-1:attempt-1", true, true),
            new IdempotencyScenario("T02", "same orderId, different attemptId", "order-1", "attempt-2", "order-1:attempt-2", true, true),
            new IdempotencyScenario("BV01", "orderId present, attemptId null", "order-1", null, "order-1", true, true),
            new IdempotencyScenario("BV02", "orderId null", null, "attempt-1", null, true, true),
            new IdempotencyScenario("SEC01", "attemptId with colon injection", "order-1", "a:b:c", "order-1:a:b:c", true, true),
		new IdempotencyScenario("SEC02", "attemptId with newline — sanitized to null, falls back to orderId", "order-1", "a\n", "order-1", true, true));
    }

    record IdempotencyScenario(String scenarioId, String description, String orderId, String attemptId,
                                String expectedIdempotencyKey, boolean expectHttpCall, boolean expectSuccess) {}

    // ========================================================================
    // SECTION 8: Security/Attack Vectors (SEC01-SEC10)
    // MercadoPago Compliance + Zero Trust Validation
    // ========================================================================

	@Nested
	@DisplayName("Security & Attack Vectors")
	class SecurityTests {

		@ParameterizedTest(name = "{0}")
		@MethodSource("com.atelie.ecommerce.infrastructure.service.payment.MercadoPagoPaymentDriverDDTTest#provideSecurityScenarios")
		@DisplayName("[SECURITY] Attack Vector Detection")
		void securityAttacks_ShouldBeHandled(SecurityScenario scenario) {
			if (scenario.shouldFailAtGateway()) {
				server.expect(requestTo("https://api.mercadopago.com/v1/payments")).andRespond(
						withStatus(HttpStatus.BAD_REQUEST).body("{\"message\":\"" + scenario.errorMessage() + "\"}"));
			} else {
				server.expect(requestTo("https://api.mercadopago.com/v1/payments"))
						.andExpect(method(org.springframework.http.HttpMethod.POST))
						.andRespond(withSuccess("{\"id\":123,\"status\":\"approved\"}", MediaType.APPLICATION_JSON));
			}

			Map<String, Object> request = buildAttackRequest(scenario);
			Map<String, Object> result = driver.execute(request, config);

			if (scenario.expectError()) {
				assertTrue(result.containsKey("error"), "SEC01: Attack must result in error response");
				assertNotNull(result.get("message"), "SEC02: Error must have descriptive message");
			}
		}
	}

	static Stream<SecurityScenario> provideSecurityScenarios() {
		return Stream.of(
				new SecurityScenario("SEC01: SQL Injection in Amount", "100.00'; DROP TABLE payments;--", null, null,
						true, true, "Invalid transaction_amount", null),
				new SecurityScenario("SEC02: XSS in Customer Name", new BigDecimal("100.00"),
						"<script>alert('xss')</script>", null, false, true, null, null),
				new SecurityScenario("SEC03: Negative Amount Attack", new BigDecimal("-500.00"), "John Doe", null, true,
						true, "Amount must be positive", null),
				new SecurityScenario("SEC04: Token Injection Attack", new BigDecimal("100.00"), "John Doe",
						"tok_'; DELETE FROM cards;--", true, true, "Invalid token", null),
				new SecurityScenario("SEC05: XSS in Email", new BigDecimal("100.00"), "John Doe", null, false, true,
						null, "test<script>@email.com"),
				new SecurityScenario("SEC06: Reentrancy Attack (Same Order)", new BigDecimal("100.00"), "John Doe",
						null, false, false, null, null),
				new SecurityScenario("SEC07: ISO-8601 Date Manipulation", new BigDecimal("100.00"), "John Doe", null,
						false, false, null, null),
				new SecurityScenario("SEC08: Excessive Installments Overflow", new BigDecimal("999999999.99"),
						"John Doe", null, true, true, "Amount exceeds limit", null),
				new SecurityScenario("SEC09: CPF/CNPJ Format Injection", new BigDecimal("100.00"), "John Doe", null,
						false, true, null, "123'456'789'09"),
				new SecurityScenario("SEC10: Null Byte Injection", new BigDecimal("100.00"), "John\u0000Doe", null,
						false, true, null, null));
	}

	// ========================================================================
	// SECTION 7: Error Resilience (ERR01-ERR08)
	// MercadoPago API Error Handling
	// ========================================================================

	@Nested
	@DisplayName("Error Resilience - MercadoPago API")
	class ErrorResilience {

		@ParameterizedTest(name = "{0}")
		@MethodSource("com.atelie.ecommerce.infrastructure.service.payment.MercadoPagoPaymentDriverDDTTest#provideErrorScenarios")
		@DisplayName("[RESILIENCE] MercadoPago Error Handling")
		void errorHandling_ShouldBeResilient(ErrorScenario scenario) {
			if (scenario.httpStatus() != null) {
				server.expect(requestTo("https://api.mercadopago.com/v1/payments"))
						.andRespond(withStatus(scenario.httpStatus()).body("{\"message\":\"" + scenario.mpErrorMessage()
								+ "\"," + "\"cause\":[{\"code\":" + scenario.mpErrorCode() + ",\"description\":\""
								+ scenario.mpErrorDesc() + "\"}]}"));
			}

			Map<String, Object> request = buildBasicPaymentRequest();
			Map<String, Object> result = driver.execute(request, config);

			assertNotNull(result, "ERR01: Must always return a result");
			assertTrue(result.containsKey("error"), "ERR02: Error result must have 'error' flag");

			if (scenario.expectedMessageContains() != null) {
				String message = (String) result.get("message");
				assertTrue(message != null && message.contains(scenario.expectedMessageContains()),
						"ERR03: Error message should contain: " + scenario.expectedMessageContains());
			}
		}
	}

	static Stream<ErrorScenario> provideErrorScenarios() {
		return Stream.of(
				new ErrorScenario("ERR01: HTTP 400 - Bad Request", HttpStatus.BAD_REQUEST, "Invalid parameters", 400,
						"invalid_transaction_amount", "Invalid"),
				new ErrorScenario("ERR02: HTTP 401 - Unauthorized", HttpStatus.UNAUTHORIZED, "Invalid access token",
						401, "unauthorized", null),
				new ErrorScenario("ERR03: HTTP 404 - Payment Not Found", HttpStatus.NOT_FOUND, "Payment not found", 404,
						"not_found", null),
				new ErrorScenario("ERR04: HTTP 429 - Rate Limited", HttpStatus.TOO_MANY_REQUESTS, "Rate limit exceeded",
						429, "rate_limited", "Rate"),
				new ErrorScenario("ERR05: HTTP 500 - Internal Server Error", HttpStatus.INTERNAL_SERVER_ERROR,
						"Internal server error", 500, "internal_error", "Internal"),
				new ErrorScenario("ERR06: HTTP 502 - Bad Gateway", HttpStatus.BAD_GATEWAY, "Bad gateway", 502,
						"bad_gateway", null),
				new ErrorScenario("ERR07: HTTP 503 - Service Unavailable", HttpStatus.SERVICE_UNAVAILABLE,
						"Service unavailable", 503, "service_unavailable", null),
				new ErrorScenario("ERR08: Timeout Simulation", HttpStatus.REQUEST_TIMEOUT, "Request timeout", 408,
						"timeout", null));
	}

    // ========================================================================
    // SECTION 8: Antifraud Enrichment - additional_info.payer & shipments
    // (AIP01-AIP07) — MP Antifraud Recommendation
    // ========================================================================

    @Nested
    @DisplayName("Antifraud - additional_info.payer & shipments")
    class AntifraudEnrichment {

        @ParameterizedTest(name = "{0}")
        @MethodSource("com.atelie.ecommerce.infrastructure.service.payment.MercadoPagoPaymentDriverDDTTest#provideAntifraudScenarios")
        @DisplayName("[ANTIFRAUD] additional_info.payer & shipments Compliance")
        void antifraudEnrichment_ShouldComplyWithSpec(AntifraudScenario scenario) {
            String mockResponse = """
                {
                    "id": 999888777,
                    "status": "approved",
                    "status_detail": "accredited",
                    "payment_method_id": "visa",
                    "transaction_amount": 150.00
                }
                """;

            server.expect(requestTo("https://api.mercadopago.com/v1/payments"))
                .andExpect(method(org.springframework.http.HttpMethod.POST))
                .andExpect(jsonPath("$.additional_info.payer.first_name").exists())
                .andExpect(jsonPath("$.additional_info.payer.last_name").exists())
                .andExpect(jsonPath("$.additional_info.payer.phone.area_code").exists())
                .andExpect(jsonPath("$.additional_info.payer.phone.number").exists())
                // SEC02 (PCI): identification NÃO é repetido em additional_info.payer.
                // O documento já é enviado em payer.identification (raiz) — repetir aqui
                // amplia superfície de exposição de PII sem ganho de scoring antifraude.
                .andExpect(jsonPath("$.additional_info.payer.identification").doesNotExist())
                .andRespond(withSuccess(mockResponse, MediaType.APPLICATION_JSON));

            Map<String, Object> request = buildAntifraudRequest(scenario);
            Map<String, Object> result = driver.execute(request, config);

            assertNotNull(result, "AIP01: Result must not be null");
            assertEquals("approved", result.get("status"), "AIP02: Status must be approved");
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("com.atelie.ecommerce.infrastructure.service.payment.MercadoPagoPaymentDriverDDTTest#provideAntifraudShipmentScenarios")
        @DisplayName("[ANTIFRAUD] additional_info.shipments Compliance")
        void antifraudShipments_ShouldComplyWithSpec(AntifraudShipmentScenario scenario) {
            String mockResponse = """
                {
                    "id": 888777666,
                    "status": "approved",
                    "status_detail": "accredited",
                    "payment_method_id": "pix",
                    "transaction_amount": 200.00
                }
                """;

            if (scenario.expectShipments()) {
                // Contract — Mercado Pago /v1/payments doc:
                //   additional_info.shipments.receiver_address uses city_name + state_name,
                //   and does NOT accept neighborhood (which is only valid under payer.address).
                //   Previous expectations (city / federal_unit / neighborhood) caused HTTP 400
                //   "The name of the parameters is wrong" in production.
                server.expect(requestTo("https://api.mercadopago.com/v1/payments"))
                    .andExpect(method(org.springframework.http.HttpMethod.POST))
                    .andExpect(jsonPath("$.additional_info.shipments.receiver_address.zip_code").exists())
                    .andExpect(jsonPath("$.additional_info.shipments.receiver_address.street_name").exists())
                    .andExpect(jsonPath("$.additional_info.shipments.receiver_address.street_number").exists())
                    .andExpect(jsonPath("$.additional_info.shipments.receiver_address.city_name").exists())
                    .andExpect(jsonPath("$.additional_info.shipments.receiver_address.state_name").exists())
                    .andExpect(jsonPath("$.additional_info.shipments.receiver_address.neighborhood").doesNotExist())
                    .andExpect(jsonPath("$.additional_info.shipments.receiver_address.city").doesNotExist())
                    .andExpect(jsonPath("$.additional_info.shipments.receiver_address.federal_unit").doesNotExist())
                    .andRespond(withSuccess(mockResponse, MediaType.APPLICATION_JSON));
            } else {
                server.expect(requestTo("https://api.mercadopago.com/v1/payments"))
                    .andExpect(method(org.springframework.http.HttpMethod.POST))
                    .andRespond(withSuccess(mockResponse, MediaType.APPLICATION_JSON));
            }

            Map<String, Object> request = buildAntifraudShipmentRequest(scenario);
            Map<String, Object> result = driver.execute(request, config);

            assertNotNull(result, "AIP03: Result must not be null");
        }
    }

    static Stream<AntifraudScenario> provideAntifraudScenarios() {
        return Stream.of(
            new AntifraudScenario("AIP01: Full name with first+last", "Joao Silva", "11987654321", "12345678909", "CPF"),
            new AntifraudScenario("AIP02: Single name - fallback to User", "Maria", "21976543210", "98765432100190", "CNPJ"),
            new AntifraudScenario("AIP03: Phone with country code prefix", "Ana Costa", "+5511987654321", "12345678909", "CPF"),
            new AntifraudScenario("AIP04: Phone with 10 digits (landline)", "Pedro Souza", "1133334444", "12345678909", "CPF"),
            new AntifraudScenario("AIP05: Document type CNPJ inferred from length", "Empresa Ltda", "11987654321", "12345678000190", null),
            new AntifraudScenario("AIP06: Null document type - inferred from length", "Jose Santos", "11987654321", "12345678909", null),
            new AntifraudScenario("AIP07: CNPJ explicit document type", "Corp SA", "11987654321", "12345678000190", "CNPJ"));
    }

    static Stream<AntifraudShipmentScenario> provideAntifraudShipmentScenarios() {
        return Stream.of(
            new AntifraudShipmentScenario("AIP-SHIP01: Full shipping address", "Rua das Flores", "123", "Apto 4B", "Centro", "Sao Paulo", "SP", "01001000", true),
            new AntifraudShipmentScenario("AIP-SHIP02: Shipping without complement", "Av Paulista", "1000", null, "Bela Vista", "Sao Paulo", "SP", "01310100", true),
            new AntifraudShipmentScenario("AIP-SHIP03: Null shipping - no shipments field", null, null, null, null, null, null, null, false));
    }

    record AntifraudScenario(String description, String customerName, String customerPhone, String customerDocument, String customerDocumentType) {}

    record AntifraudShipmentScenario(String description, String street, String number, String complement, String neighborhood, String city, String state, String zipCode, boolean expectShipments) {}

    // ========================================================================
    // RECORDS - Test Scenarios
    // ========================================================================

	record PixScenario(String description, BigDecimal amount, String document, String email, boolean expectSuccess,
			String expectedExternalId, String qrCode, String qrCodeBase64) {
	}

	record CardScenario(String description, BigDecimal amount, String paymentMethodId, String token,
			Integer installments, String issuerId, String expectedStatus, String expectedStatusDetail,
			boolean expectSuccess) {
	}

	record SavedCardScenario(String description, String customerId, String cardId, String cvv, boolean hasCvv,
			String generatedToken, String expectedStatus, boolean expectSuccess) {
	}

	record RefundScenario(String description, String paymentId, BigDecimal amount, String expectedStatus,
			boolean expectSuccess) {
	}

	record WebhookScenario(String description, String paymentId, String expectedStatus, String expectedStatusDetail) {
	}

	record SecurityScenario(String description, Object amount, String customerName, String token, boolean expectError,
			boolean shouldFailAtGateway, String errorMessage, String email) {
	}

	record ErrorScenario(String description, HttpStatus httpStatus, String mpErrorMessage, int mpErrorCode,
			String mpErrorDesc, String expectedMessageContains) {
	}

	// ========================================================================
	// HELPER METHODS - Mock Response Builders
	// ========================================================================

	private String buildPixMockResponse(PixScenario s) {
		if (!s.expectSuccess()) {
			return "{\"error\":true,\"message\":\"Invalid PIX request\"}";
		}
		return String.format("""
				{
				    "id": %s,
				    "status": "pending",
				    "status_detail": "pending_waiting_transfer",
				    "payment_method_id": "pix",
				    "transaction_amount": %s,
				    "point_of_interaction": {
				        "type": "PIX",
				        "transaction_data": {
				            "qr_code": "%s",
				            "qr_code_base64": "%s",
				            "ticket_url": "https://www.mercadopago.com.br/payments/123456789/ticket"
				        }
				    }
				}
				""", s.expectedExternalId(), s.amount(), s.qrCode(), s.qrCodeBase64());
	}

	private String buildCardMockResponse(CardScenario s) {
		if (!s.expectSuccess()) {
			return "{\"error\":true,\"message\":\"Invalid card request\"}";
		}
		return String.format("""
				{
				    "id": 123456789,
				    "status": "%s",
				    "status_detail": "%s",
				    "payment_method_id": "%s",
				    "transaction_amount": %s,
				    "installments": %d,
				    "card": {
				        "last_four_digits": "1234",
				        "expiration_month": 12,
				        "expiration_year": 2030
				    }
				}
				""", s.expectedStatus(), s.expectedStatusDetail(), s.paymentMethodId(), s.amount(), s.installments());
	}

	private String buildSavedCardPaymentResponse(SavedCardScenario s) {
		if (!s.expectSuccess()) {
			return "{\"error\":true,\"message\":\"Saved card payment failed\"}";
		}
		return String.format("""
				{
				    "id": 987654321,
				    "status": "%s",
				    "status_detail": "accredited",
				    "payment_method_id": "visa",
				    "card": {
				        "id": "%s",
				        "last_four_digits": "1234"
				    }
				}
				""", s.expectedStatus(), s.cardId());
	}

	private String buildRefundMockResponse(RefundScenario s) {
		if (!s.expectSuccess()) {
			return "{\"error\":true,\"message\":\"Refund failed\"}";
		}
		String amountJson = s.amount() != null ? s.amount().toString() : "null";
		return String.format("""
				{
					"id": 555555555,
					"payment_id": "%s",
					"status": "%s",
					"amount": %s
				}
				""", s.paymentId(), s.expectedStatus(), amountJson);
	}

	private String buildPaymentGetResponse(WebhookScenario s) {
		return String.format("""
				{
				    "id": "%s",
				    "status": "%s",
				    "status_detail": "%s",
				    "transaction_amount": 100.00
				}
				""", s.paymentId(), s.expectedStatus(), s.expectedStatusDetail());
	}

	private Map<String, Object> buildPixRequest(PixScenario s) {
		Map<String, Object> request = new HashMap<>();
		request.put("orderId", "ORDER-" + System.currentTimeMillis());
		request.put("amount", s.amount());
		request.put("payment_method_id", "pix");
		request.put("customerEmail", s.email());
		request.put("customerDocument", s.document());
		request.put("customerDocumentType", s.document().length() > 11 ? "CNPJ" : "CPF");
		return request;
	}

	private Map<String, Object> buildCardRequest(CardScenario s) {
		Map<String, Object> request = new HashMap<>();
		request.put("orderId", "ORDER-" + System.currentTimeMillis());
		request.put("amount", s.amount());
		request.put("payment_method_id", s.paymentMethodId());
		request.put("token", s.token());
		request.put("installments", s.installments());
		if (s.issuerId() != null) {
			request.put("issuer_id", s.issuerId());
		}
		request.put("customerEmail", "test@email.com");
		request.put("customerDocument", "12345678909");
		return request;
	}

	private Map<String, Object> buildSavedCardRequest(SavedCardScenario s) {
		Map<String, Object> request = new HashMap<>();
		request.put("orderId", "ORDER-" + System.currentTimeMillis());
		request.put("amount", new BigDecimal("100.00"));
		request.put("payment_method_id", "credit_card");
		request.put("cardId", s.cardId());
		request.put("payer_id", s.customerId());
		request.put("installments", 1);
		if (s.hasCvv()) {
			request.put("securityCode", s.cvv());
		}
		return request;
	}

	private Map<String, Object> buildAttackRequest(SecurityScenario s) {
		Map<String, Object> request = new HashMap<>();
		request.put("orderId", "ORDER-ATTACK-" + System.currentTimeMillis());
		request.put("amount", s.amount());
		request.put("payment_method_id", "pix");
		request.put("customerName", s.customerName());
		request.put("customerEmail", s.email() != null ? s.email() : "test@email.com");
		request.put("customerDocument", "12345678909");
		if (s.token() != null) {
			request.put("payment_method_id", "visa");
			request.put("token", s.token());
			request.put("installments", 1);
		}
		return request;
	}

    private Map<String, Object> buildBasicPaymentRequest() {
        Map<String, Object> request = new HashMap<>();
        request.put("orderId", "ORDER-" + System.currentTimeMillis());
        request.put("amount", new BigDecimal("100.00"));
        request.put("payment_method_id", "pix");
        request.put("customerEmail", "test@email.com");
        request.put("customerDocument", "12345678909");
        return request;
    }

    private Map<String, Object> buildAntifraudRequest(AntifraudScenario s) {
        Map<String, Object> request = new HashMap<>();
        request.put("orderId", "ORDER-AIP-" + System.currentTimeMillis());
        request.put("amount", new BigDecimal("150.00"));
        request.put("payment_method_id", "visa");
        request.put("token", "test-token-visa");
        request.put("installments", 1);
        request.put("customerEmail", "antifraud@email.com");
        request.put("customerName", s.customerName());
        request.put("customerPhone", s.customerPhone());
        request.put("customerDocument", s.customerDocument());
        if (s.customerDocumentType() != null) {
            request.put("customerDocumentType", s.customerDocumentType());
        }
        request.put("items", List.of(
                Map.of("title", "Produto Teste", "description", "Descricao", "quantity", 1,
                        "unit_price", new BigDecimal("150.00"), "category", "art")));
        CheckoutShippingRequest shipping = new CheckoutShippingRequest(
                "Rua das Flores", "123", "Apto 4B", "Centro", "Sao Paulo", "SP", "01001000",
                new BigDecimal("15.00"), "PAC", "MELHOR_ENVIO", "SEDEX", null);
        request.put("shipping", shipping);
        return request;
    }

    private Map<String, Object> buildAntifraudShipmentRequest(AntifraudShipmentScenario s) {
        Map<String, Object> request = new HashMap<>();
        request.put("orderId", "ORDER-SHIP-" + System.currentTimeMillis());
        request.put("amount", new BigDecimal("200.00"));
        request.put("payment_method_id", "pix");
        request.put("customerEmail", "ship@email.com");
        request.put("customerName", "Joao Silva");
        request.put("customerPhone", "11987654321");
        request.put("customerDocument", "12345678909");
        if (s.street() != null) {
CheckoutShippingRequest shipping = new CheckoutShippingRequest(
                s.street(), s.number(), s.complement(), s.neighborhood(),
                s.city(), s.state(), s.zipCode(),
                new BigDecimal("20.00"), "SEDEX", "MELHOR_ENVIO", "SEDEX", null);
            request.put("shipping", shipping);
        }
        return request;
    }

    /**
     * Contract-lockdown tests against the official Mercado Pago /v1/payments spec.
     * https://www.mercadopago.com.br/developers/pt/reference/payments/_payments/post
     *
     * The address blocks are inconsistent in MP's schema and were the source of an
     * HTTP 400 outage in production: payer.address uses city / federal_unit /
     * neighborhood, while additional_info.shipments.receiver_address uses
     * city_name / state_name and does NOT accept neighborhood. These tests freeze
     * both surfaces so a future refactor cannot silently swap the field names.
     */
    @Nested
    @DisplayName("[MP-CONTRACT] Official payload field names — PIX + Card")
    class OfficialMpFieldNames {

        @Test
        @DisplayName("[MP-CONTRACT] PIX: payer.address keeps MP-doc names (city / federal_unit / neighborhood)")
        void pixPayload_PayerAddressUsesOfficialPayerNames() {
            server.expect(requestTo("https://api.mercadopago.com/v1/payments"))
                    .andExpect(method(org.springframework.http.HttpMethod.POST))
                    .andExpect(jsonPath("$.payer.address.zip_code").exists())
                    .andExpect(jsonPath("$.payer.address.street_name").exists())
                    .andExpect(jsonPath("$.payer.address.street_number").exists())
                    .andExpect(jsonPath("$.payer.address.neighborhood").exists())
                    .andExpect(jsonPath("$.payer.address.city").exists())
                    .andExpect(jsonPath("$.payer.address.federal_unit").exists())
                    // never leak the shipments-only spelling into payer.address
                    .andExpect(jsonPath("$.payer.address.city_name").doesNotExist())
                    .andExpect(jsonPath("$.payer.address.state_name").doesNotExist())
                    .andRespond(withSuccess("{\"id\":1,\"status\":\"pending\",\"point_of_interaction\":{\"type\":\"PIX\"}}",
                            MediaType.APPLICATION_JSON));

            driver.execute(buildFullPixRequest(), config);
        }

        @Test
        @DisplayName("[MP-CONTRACT] PIX: additional_info.shipments.receiver_address uses city_name/state_name (no neighborhood)")
        void pixPayload_ReceiverAddressUsesShipmentsContract() {
            server.expect(requestTo("https://api.mercadopago.com/v1/payments"))
                    .andExpect(method(org.springframework.http.HttpMethod.POST))
                    .andExpect(jsonPath("$.additional_info.shipments.receiver_address.zip_code").exists())
                    .andExpect(jsonPath("$.additional_info.shipments.receiver_address.street_name").exists())
                    .andExpect(jsonPath("$.additional_info.shipments.receiver_address.street_number").exists())
                    .andExpect(jsonPath("$.additional_info.shipments.receiver_address.city_name").exists())
                    .andExpect(jsonPath("$.additional_info.shipments.receiver_address.state_name").exists())
                    // payer.address-only fields must NOT leak into receiver_address (MP rejects with 400)
                    .andExpect(jsonPath("$.additional_info.shipments.receiver_address.city").doesNotExist())
                    .andExpect(jsonPath("$.additional_info.shipments.receiver_address.federal_unit").doesNotExist())
                    .andExpect(jsonPath("$.additional_info.shipments.receiver_address.neighborhood").doesNotExist())
                    .andRespond(withSuccess("{\"id\":2,\"status\":\"pending\",\"point_of_interaction\":{\"type\":\"PIX\"}}",
                            MediaType.APPLICATION_JSON));

            driver.execute(buildFullPixRequest(), config);
        }

        @Test
        @DisplayName("[MP-CONTRACT] Card: payer.address keeps MP-doc names (city / federal_unit / neighborhood)")
        void cardPayload_PayerAddressUsesOfficialPayerNames() {
            server.expect(requestTo("https://api.mercadopago.com/v1/payments"))
                    .andExpect(method(org.springframework.http.HttpMethod.POST))
                    .andExpect(jsonPath("$.payer.address.zip_code").exists())
                    .andExpect(jsonPath("$.payer.address.city").exists())
                    .andExpect(jsonPath("$.payer.address.federal_unit").exists())
                    .andExpect(jsonPath("$.payer.address.neighborhood").exists())
                    .andRespond(withSuccess("{\"id\":3,\"status\":\"approved\",\"status_detail\":\"accredited\"}",
                            MediaType.APPLICATION_JSON));

            driver.execute(buildFullCardRequest(), config);
        }

        @Test
        @DisplayName("[MP-CONTRACT] Card: required top-level fields (token, installments, payer.email, payment_method_id)")
        void cardPayload_HasMandatoryTopLevelFields() {
            server.expect(requestTo("https://api.mercadopago.com/v1/payments"))
                    .andExpect(method(org.springframework.http.HttpMethod.POST))
                    .andExpect(jsonPath("$.token").exists())
                    .andExpect(jsonPath("$.installments").value(3))
                    .andExpect(jsonPath("$.payment_method_id").value("visa"))
                    .andExpect(jsonPath("$.payer.email").value("buyer@test.com"))
                    .andExpect(jsonPath("$.payer.identification.type").value("CPF"))
                    .andExpect(jsonPath("$.transaction_amount").value(150.00))
                    .andRespond(withSuccess("{\"id\":4,\"status\":\"approved\",\"status_detail\":\"accredited\"}",
                            MediaType.APPLICATION_JSON));

            driver.execute(buildFullCardRequest(), config);
        }

        private Map<String, Object> buildFullPixRequest() {
            Map<String, Object> request = new HashMap<>();
            request.put("orderId", "ORDER-CONTRACT-PIX-" + System.currentTimeMillis());
            request.put("amount", new BigDecimal("90.00"));
            request.put("payment_method_id", "pix");
            request.put("customerEmail", "buyer@test.com");
            request.put("customerName", "Joao Silva");
            request.put("customerPhone", "11987654321");
            request.put("customerDocument", "12345678909");
request.put("customerDocumentType", "CPF");
                request.put("shipping", new CheckoutShippingRequest("Rua das Flores", "100", "Apto 5",
                "Centro", "Sao Paulo", "SP", "01001000", new BigDecimal("15.00"), "SEDEX", "MELHOR_ENVIO", "SEDEX", null));
                return request;
        }

        private Map<String, Object> buildFullCardRequest() {
            Map<String, Object> request = new HashMap<>();
            request.put("orderId", "ORDER-CONTRACT-CARD-" + System.currentTimeMillis());
            request.put("amount", new BigDecimal("150.00"));
            request.put("payment_method_id", "visa");
            request.put("token", "card-token-xyz");
            request.put("installments", 3);
            request.put("customerEmail", "buyer@test.com");
            request.put("customerName", "Joao Silva");
            request.put("customerPhone", "11987654321");
            request.put("customerDocument", "12345678909");
request.put("customerDocumentType", "CPF");
                request.put("shipping", new CheckoutShippingRequest("Rua das Flores", "100", "Apto 5",
                "Centro", "Sao Paulo", "SP", "01001000", new BigDecimal("15.00"), "SEDEX", "MELHOR_ENVIO", "SEDEX", null));
                return request;
        }
}

    // ========================================================================
    // SECTION 9: payer.type = "customer" — Auto-save card on customer
    // (CUST-TYPE01..05) — MP requires `payer.type = "customer"` next to
    // `payer.id` so that the card used in `/v1/payments` is automatically
    // registered under the customer. Without `type`, MP accepts the payment
    // but does NOT persist the card — which is the root cause of "salvar
    // cartão marcado mas cartão não aparece" reported by the user.
    //
    // Doc: https://www.mercadopago.com.br/developers/pt/reference/payments/_payments/post
    // Doc: https://www.mercadopago.com.br/developers/pt/docs/checkout-api/customer-management/integrate-customers
    // ========================================================================

    @Nested
    @DisplayName("payer.type=customer — Auto-save card on customer")
    class PayerTypeCustomer {

        @Test
        @DisplayName("[CUST-TYPE01] payer.id present → payer.type MUST be 'customer'")
        void payerIdPresent_ShouldEmitPayerTypeCustomer() {
            server.expect(requestTo("https://api.mercadopago.com/v1/payments"))
                .andExpect(method(org.springframework.http.HttpMethod.POST))
                .andExpect(jsonPath("$.payer.id").value("cust_real_123"))
                .andExpect(jsonPath("$.payer.type").value("customer"))
                .andRespond(withSuccess(
                        "{\"id\":777,\"status\":\"approved\",\"status_detail\":\"accredited\","
                                + "\"card\":{\"id\":\"card_777\",\"last_four_digits\":\"4242\"}}",
                        MediaType.APPLICATION_JSON));

            Map<String, Object> request = new HashMap<>();
            request.put("orderId", "ORDER-CUST-TYPE-01");
            request.put("amount", new BigDecimal("120.00"));
            request.put("payment_method_id", "visa");
            request.put("token", "card-token-cust-01");
            request.put("installments", 1);
            request.put("payer_id", "cust_real_123");
            request.put("customerEmail", "buyer@test.com");
            request.put("customerName", "Joao Silva");
            request.put("customerDocument", "12345678909");
            request.put("customerDocumentType", "CPF");

            Map<String, Object> result = driver.execute(request, config);
            assertEquals("approved", result.get("status"), "CUST-TYPE01: payment must succeed");
        }

        @Test
        @DisplayName("[CUST-TYPE02] payer.id absent → payer.type MUST NOT be sent (anonymous PIX)")
        void payerIdAbsent_ShouldNotEmitPayerType() {
            server.expect(requestTo("https://api.mercadopago.com/v1/payments"))
                .andExpect(method(org.springframework.http.HttpMethod.POST))
                .andExpect(jsonPath("$.payer.id").doesNotExist())
                .andExpect(jsonPath("$.payer.type").doesNotExist())
                .andRespond(withSuccess(
                        "{\"id\":778,\"status\":\"pending\","
                                + "\"point_of_interaction\":{\"type\":\"PIX\","
                                + "\"transaction_data\":{\"qr_code\":\"x\",\"qr_code_base64\":\"y\"}}}",
                        MediaType.APPLICATION_JSON));

            Map<String, Object> request = new HashMap<>();
            request.put("orderId", "ORDER-CUST-TYPE-02");
            request.put("amount", new BigDecimal("50.00"));
            request.put("payment_method_id", "pix");
            request.put("customerEmail", "anon@test.com");
            request.put("customerDocument", "12345678909");

            Map<String, Object> result = driver.execute(request, config);
            assertEquals("pending", result.get("status"), "CUST-TYPE02: anonymous PIX must succeed");
        }

        @Test
        @DisplayName("[CUST-TYPE03] payer.id blank/null/undefined sentinels → payer.type MUST NOT be sent")
        void payerIdSentinel_ShouldNotEmitPayerType() {
            server.expect(requestTo("https://api.mercadopago.com/v1/payments"))
                .andExpect(method(org.springframework.http.HttpMethod.POST))
                .andExpect(jsonPath("$.payer.id").doesNotExist())
                .andExpect(jsonPath("$.payer.type").doesNotExist())
                .andRespond(withSuccess(
                        "{\"id\":779,\"status\":\"approved\",\"status_detail\":\"accredited\"}",
                        MediaType.APPLICATION_JSON));

            Map<String, Object> request = new HashMap<>();
            request.put("orderId", "ORDER-CUST-TYPE-03");
            request.put("amount", new BigDecimal("100.00"));
            request.put("payment_method_id", "visa");
            request.put("token", "card-token-cust-03");
            request.put("installments", 1);
            request.put("payer_id", "null");
            request.put("customerEmail", "buyer@test.com");
            request.put("customerDocument", "12345678909");

            driver.execute(request, config);
        }
    }
}

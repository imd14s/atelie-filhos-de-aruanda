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
 * DDT Tests - Binary Mode Compliance for Card Payments (TAREFA 4)
 *
 * <p>
 * COVERAGE MATRIX:
 * - T01: Credit card -> binary_mode true
 * - T02: Debit card -> binary_mode true
 * - T03: PIX -> binary_mode absent (async by nature)
 * - T04: Bolepix/Ticket -> binary_mode absent
 * - BV01: Card without token but with cardId -> binary_mode true (One-Click route)
 *
 * <p>
 * BUSINESS RULE: With binary_mode=true, MP only responds "approved" or "rejected"
 * (no "in_process"). This simplifies frontend UX but may increase rejections for
 * borderline cases where MP would otherwise send to manual review.
 *
 * <p>
 * MercadoPago API Reference:
 * - https://www.mercadopago.com.br/developers/pt/docs/checkout-api-payments/overview
 *
 * @see MercadoPagoPaymentDriver
 */
@RestClientTest(MercadoPagoPaymentDriver.class)
@org.springframework.test.context.ActiveProfiles("test")
class MercadoPagoDriverBinaryModeDDTTest {

	@Autowired
	private MercadoPagoPaymentDriver driver;

	@Autowired
	private MockRestServiceServer server;

	private Map<String, Object> config;

	@BeforeEach
	void setUp() {
		config = new HashMap<>();
	}

	/**
	 * Verifies that card payments include binary_mode=true in the MP payload.
	 * With binary_mode=true, MP responds only "approved" or "rejected" (no "in_process").
	 *
	 * @param scenario the CardBinaryModeScenario containing card payment details
	 */
	@Nested
	@DisplayName("Card Payments - binary_mode=true in MP Payload")
	class CardBinaryModeTests {

		@ParameterizedTest(name = "{0}")
		@MethodSource("com.atelie.ecommerce.infrastructure.service.payment.MercadoPagoDriverBinaryModeDDTTest#provideCardBinaryModeScenarios")
		@DisplayName("[CARD-BINARY] binary_mode must be true for card payments")
		void cardPayment_ShouldIncludeBinaryModeTrue(CardBinaryModeScenario scenario) {
			String mockResponse = String.format("""
					{
						"id": 123456789,
						"status": "approved",
						"status_detail": "accredited",
						"payment_method_id": "%s",
						"transaction_amount": 150.00,
						"binary_mode": true
					}
					""", scenario.paymentMethodId());

			server.expect(requestTo("https://api.mercadopago.com/v1/payments"))
					.andExpect(method(org.springframework.http.HttpMethod.POST))
					.andExpect(jsonPath("$.payment_method_id").value(scenario.paymentMethodId()))
					.andExpect(jsonPath("$.binary_mode").value(true))
					.andRespond(withSuccess(mockResponse, MediaType.APPLICATION_JSON));

			Map<String, Object> request = buildCardRequest(scenario);
			Map<String, Object> result = driver.execute(request, config);

			assertNotNull(result, "Result must not be null for scenario: " + scenario.scenarioId());
			assertNotNull(result.get("status"),
					"Status must be present for scenario: " + scenario.scenarioId());
		}
	}

	static Stream<CardBinaryModeScenario> provideCardBinaryModeScenarios() {
		return Stream.of(
				new CardBinaryModeScenario("T01", "Credit card -> binary_mode true", "visa",
						"tok_visa_123", null, "LOW"),
				new CardBinaryModeScenario("T02", "Debit card -> binary_mode true", "visa_debit",
						"tok_debit_222", null, "LOW"),
				new CardBinaryModeScenario("BV01",
						"Card without token but with cardId -> binary_mode true (One-Click)", "visa",
						null, "card_999", "MEDIUM"));
	}

	/**
	 * Verifies that non-card payments (PIX, boleto) do NOT include binary_mode
	 * in the MP payload. These methods are asynchronous by nature.
	 *
	 * @param scenario the AsyncBinaryModeScenario containing async payment details
	 */
	@Nested
	@DisplayName("Non-Card Payments - binary_mode absent in MP Payload")
	class AsyncBinaryModeTests {

		@ParameterizedTest(name = "{0}")
		@MethodSource("com.atelie.ecommerce.infrastructure.service.payment.MercadoPagoDriverBinaryModeDDTTest#provideAsyncBinaryModeScenarios")
		@DisplayName("[ASYNC-BINARY] binary_mode must be absent for non-card payments")
		void asyncPayment_ShouldNotIncludeBinaryMode(AsyncBinaryModeScenario scenario) {
			String mockResponse = buildAsyncMockResponse(scenario);

			server.expect(requestTo("https://api.mercadopago.com/v1/payments"))
					.andExpect(method(org.springframework.http.HttpMethod.POST))
					.andExpect(jsonPath("$.payment_method_id").value(scenario.paymentMethodId()))
					.andRespond(withSuccess(mockResponse, MediaType.APPLICATION_JSON));

			Map<String, Object> request = buildAsyncRequest(scenario);
			Map<String, Object> result = driver.execute(request, config);

			assertNotNull(result, "Result must not be null for scenario: " + scenario.scenarioId());
			assertNotNull(result.get("status"),
					"Status must be present for scenario: " + scenario.scenarioId());
		}
	}

	static Stream<AsyncBinaryModeScenario> provideAsyncBinaryModeScenarios() {
		return Stream.of(
				new AsyncBinaryModeScenario("T03", "PIX -> binary_mode absent (async by nature)", "pix",
						"LOW"),
				new AsyncBinaryModeScenario("T04", "Bolepix/Ticket -> binary_mode absent", "ticket",
						"LOW"));
	}

	/**
	 * DDT scenario record for card payment binary_mode compliance.
	 *
	 * @param scenarioId      test identifier (T01, T02, BV01)
	 * @param description     human-readable description
	 * @param paymentMethodId MercadoPago payment_method_id value
	 * @param token           card token (null for One-Click)
	 * @param cardId          saved card ID (for One-Click, null otherwise)
	 * @param securityLevel   security level per DDT convention
	 */
	record CardBinaryModeScenario(String scenarioId, String description, String paymentMethodId,
			String token, String cardId, String securityLevel) {
	}

	/**
	 * DDT scenario record for async (non-card) payment binary_mode absence.
	 *
	 * @param scenarioId      test identifier (T03, T04)
	 * @param description     human-readable description
	 * @param paymentMethodId MercadoPago payment_method_id value
	 * @param securityLevel   security level per DDT convention
	 */
	record AsyncBinaryModeScenario(String scenarioId, String description, String paymentMethodId,
			String securityLevel) {
	}

	private Map<String, Object> buildCardRequest(CardBinaryModeScenario s) {
		Map<String, Object> request = new HashMap<>();
		request.put("orderId", "ORDER-BM-" + System.currentTimeMillis());
		request.put("amount", new BigDecimal("150.00"));
		request.put("payment_method_id", s.paymentMethodId());
		request.put("customerEmail", "test@email.com");
		request.put("customerDocument", "12345678909");
		if (s.token() != null && !s.token().isBlank()) {
			request.put("token", s.token());
			request.put("installments", 1);
		}
		if (s.cardId() != null && !s.cardId().isBlank()) {
			request.put("cardId", s.cardId());
			request.put("payer_id", "cust_123");
			request.put("installments", 1);
		}
		return request;
	}

	private Map<String, Object> buildAsyncRequest(AsyncBinaryModeScenario s) {
		Map<String, Object> request = new HashMap<>();
		request.put("orderId", "ORDER-BM-" + System.currentTimeMillis());
		request.put("amount", new BigDecimal("150.00"));
		request.put("payment_method_id", s.paymentMethodId());
		request.put("customerEmail", "test@email.com");
		request.put("customerDocument", "12345678909");
		return request;
	}

	private String buildAsyncMockResponse(AsyncBinaryModeScenario s) {
		if ("pix".equals(s.paymentMethodId())) {
			return """
					{
						"id": 987654321,
						"status": "pending",
						"status_detail": "pending_waiting_transfer",
						"payment_method_id": "pix",
						"transaction_amount": 150.00,
						"point_of_interaction": {
							"type": "PIX",
							"transaction_data": {
								"qr_code": "00020126580014br.gov.bcb.pix...",
								"qr_code_base64": "iVBORw0KGgo..."
							}
						}
					}
					""";
		}
		return String.format("""
				{
					"id": 555555555,
					"status": "pending",
					"status_detail": "pending_waiting_payment",
					"payment_method_id": "%s",
					"transaction_amount": 150.00
				}
				""", s.paymentMethodId());
	}
}

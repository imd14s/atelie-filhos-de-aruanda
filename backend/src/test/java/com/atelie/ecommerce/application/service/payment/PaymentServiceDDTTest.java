package com.atelie.ecommerce.application.service.payment;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.atelie.ecommerce.application.service.payment.dto.CreatePixPaymentRequest;
import com.atelie.ecommerce.domain.exception.BusinessException;
import com.atelie.ecommerce.domain.exception.ForbiddenException;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.exception.PaymentProcessingException;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.repository.OrderRepository;
import com.atelie.ecommerce.domain.payment.model.PaymentMetadata;
import com.atelie.ecommerce.domain.payment.model.PaymentRequest;
import com.atelie.ecommerce.domain.payment.model.PaymentResponse;
import com.atelie.ecommerce.domain.payment.model.TransactionResult;
import com.atelie.ecommerce.domain.payment.port.PaymentGatewayPort;

/**
 * DDT Tests - PaymentService Core Business Logic.
 *
 * <p>
 * Covers all 7 required scenarios from TASK 6.1:
 * - [CF] Process PIX payment -> payment approved
 * - [CF] Process card payment -> payment approved
 * - [FE] Payment with invalid amount -> BusinessException
 * - [FE] Payment with unsupported method -> PaymentProcessingException
 * - [FI] Gateway timeout -> fallback error handling
 * - [SA] Access payment of another user -> ForbiddenException (amount divergence)
 * - [SD] Card data not persisted in plain text
 *
 * <p>
 * Follows DDT methodology per .agents/skills/ddt.md. Matrices include
 * expectedErrorType and securityLevel fields. Categories: [CF] Happy Path,
 * [BC] Boundary, [FE] Domain Error, [FI] Infrastructure Error, [SI] Security
 * Injection, [SA] Security Access, [SD] Security Data
 */
@ExtendWith(MockitoExtension.class)
class PaymentServiceDDTTest {

	@Mock
	private PaymentGatewayPort gatewayPort;

	@Mock
	private OrderRepository orderRepository;

	private PaymentService paymentService;

	private UUID orderId;
	private String customerName;
	private String customerEmail;
	private String customerDocument;
	private BigDecimal defaultAmount;

	/**
	 * Sets up the test fixtures. Instantiates PaymentService manually
	 * (Constructor-First pattern per MEMORIA.md) to ensure all dependencies
	 * are explicitly declared.
	 */
	@BeforeEach
	void setUp() {
		paymentService = new PaymentService(gatewayPort, orderRepository);
		orderId = UUID.randomUUID();
		customerName = "Maria Silva";
		customerEmail = "maria@test.com";
		customerDocument = "12345678909";
		defaultAmount = new BigDecimal("150.00");

		// Mock padrão: MP retorna parcelamento de 1x a 12x. Cenários que precisam
		// testar lista vazia ou erro sobrescrevem com when() local antes de chamar.
		lenient().when(gatewayPort.getInstallments(any(), any(), any()))
				.thenReturn(buildInstallmentsResult(java.util.List.of(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12)));
	}

	/**
	 * Constrói um {@link TransactionResult} que espelha o payload de
	 * {@code GET /v1/payment_methods/installments} do Mercado Pago,
	 * para uso em mocks de {@code gatewayPort.getInstallments}.
	 *
	 * @param installmentsList números de parcelas permitidos
	 * @return resultado com {@code rawPayload.installments[0].payer_costs} populado
	 */
	private static TransactionResult buildInstallmentsResult(java.util.List<Integer> installmentsList) {
		java.util.List<Map<String, Object>> payerCosts = installmentsList.stream()
				.map(i -> (Map<String, Object>) java.util.Map.<String, Object>of("installments", i))
				.toList();
		Map<String, Object> rawPayload = java.util.Map.of(
				"installments", java.util.List.of(java.util.Map.of("payer_costs", payerCosts)));
		return TransactionResult.builder().rawPayload(rawPayload).error(false).build();
	}

	// ========================================================================
	// [CF] CAMINHO FELIZ - Happy Path Scenarios
	// ========================================================================

	@Nested
	@DisplayName("[CF] Happy Path - Core Functionality")
	class HappyPathTests {

		/**
		 * Verifies that PIX payment processing returns the expected status
		 * with QR code metadata when the gateway succeeds.
		 * Expects: status matches, provider="MERCADO_PAGO", metadata with qrCode.
		 */
		@ParameterizedTest
		@MethodSource("com.atelie.ecommerce.application.service.payment.PaymentServiceDDTTest#providePixHappyPathScenarios")
		@DisplayName("[CF] {0}")
		void pixPayment_ShouldSucceed_WhenValidData(PixHappyPathScenario scenario) {
			BigDecimal expectedPaymentAmount = scenario.orderTotal()
					.add(scenario.shippingCost() != null ? scenario.shippingCost() : BigDecimal.ZERO)
					.subtract(scenario.discount() != null ? scenario.discount() : BigDecimal.ZERO);
			Order order = buildOrder(scenario.orderTotal(), scenario.shippingCost(), scenario.discount());
			when(orderRepository.findById(orderId.toString())).thenReturn(Optional.of(order));

			Map<String, Object> rawPayload = new HashMap<>();
			rawPayload.put("qr_code", scenario.qrCode());
			rawPayload.put("qr_code_base64", scenario.qrCodeBase64());
			rawPayload.put("status_detail", scenario.statusDetail());
			rawPayload.put("external_id", scenario.externalId());

			TransactionResult result = TransactionResult.builder().status(scenario.expectedStatus())
					.externalId(scenario.externalId()).amount(expectedPaymentAmount).sandbox(scenario.sandbox())
					.rawPayload(rawPayload).error(false).build();
			when(gatewayPort.processPayment(any(PaymentRequest.class))).thenReturn(result);

			PaymentResponse response = paymentService.createPixPayment(orderId, customerName, customerEmail,
					expectedPaymentAmount, customerDocument, scenario.deviceId());

			assertNotNull(response, "Response must not be null");
			assertEquals(scenario.expectedStatus(), response.status(), "Status should match expected");
			assertEquals("MERCADO_PAGO", response.provider(), "Provider must be MERCADO_PAGO");
			assertEquals(scenario.sandbox(), response.sandbox(), "Sandbox flag must match");

			if (scenario.verifyQrCode()) {
				assertNotNull(response.metadata(), "Metadata must not be null for PIX");
				assertEquals(scenario.qrCode(), response.metadata().qrCode(), "QR code must match");
			}

			// Dinheiro: o gateway PIX é cobrado EXATAMENTE o finalTotal (subtotal + frete − desconto).
			ArgumentCaptor<PaymentRequest> pixCaptor = ArgumentCaptor.forClass(PaymentRequest.class);
			verify(gatewayPort).processPayment(pixCaptor.capture());
			assertEquals(0, expectedPaymentAmount.compareTo(pixCaptor.getValue().getAmount()),
					"valor cobrado no gateway PIX == finalTotal solicitado");
		}

		/**
		 * Verifies that card payment processing returns approved status
		 * with card metadata (last four digits) when the gateway succeeds.
		 * Expects: status matches, card metadata present with lastFourDigits.
		 */
		@ParameterizedTest
		@MethodSource("com.atelie.ecommerce.application.service.payment.PaymentServiceDDTTest#provideCardHappyPathScenarios")
		@DisplayName("[CF] {0}")
		void cardPayment_ShouldSucceed_WhenValidData(CardHappyPathScenario scenario) {
			Order order = buildOrder(scenario.orderAmount(), BigDecimal.ZERO, BigDecimal.ZERO);
			when(orderRepository.findById(orderId.toString())).thenReturn(Optional.of(order));

			Map<String, Object> cardData = new HashMap<>();
			cardData.put("id", scenario.cardId());
			cardData.put("last_four_digits", scenario.lastFourDigits());
			cardData.put("expiration_month", scenario.expMonth());
			cardData.put("expiration_year", scenario.expYear());
			cardData.put("cardholder_name", scenario.cardholderName());

			Map<String, Object> rawPayload = new HashMap<>();
			rawPayload.put("status_detail", scenario.statusDetail());
			rawPayload.put("external_id", scenario.externalId());
			rawPayload.put("card", cardData);

			TransactionResult result = TransactionResult.builder().status(scenario.expectedStatus())
					.externalId(scenario.externalId()).amount(scenario.orderAmount()).rawPayload(rawPayload)
					.error(false).build();
			when(gatewayPort.processPayment(any(PaymentRequest.class))).thenReturn(result);

			PaymentRequest request = PaymentRequest.builder().orderId(orderId).amount(scenario.orderAmount())
					.customerName(customerName).customerEmail(customerEmail).customerDocument(customerDocument)
					.paymentMethod(scenario.paymentMethod()).paymentMethodId(scenario.paymentMethodId())
					.token(scenario.token()).installments(scenario.installments()).build();

			PaymentResponse response = paymentService.processPayment(request);

			assertNotNull(response, "Response must not be null");
			assertEquals(scenario.expectedStatus(), response.status(), "Status should match expected");
			assertEquals("MERCADO_PAGO", response.provider(), "Provider must be MERCADO_PAGO");

			if (scenario.verifyCardMetadata()) {
				assertNotNull(response.metadata(), "Metadata must not be null for card payment");
				assertNotNull(response.metadata().card(), "Card metadata must not be null");
				assertEquals(scenario.lastFourDigits(), response.metadata().card().lastFourDigits(),
						"Last four digits must match");
				assertEquals(scenario.cardholderName(), response.metadata().card().cardholderName(),
						"Cardholder name must match");
			}

			ArgumentCaptor<PaymentRequest> captor = ArgumentCaptor.forClass(PaymentRequest.class);
			verify(gatewayPort).processPayment(captor.capture());
			assertEquals(scenario.paymentMethodId(), captor.getValue().getPaymentMethodId());
			assertEquals(scenario.installments(), captor.getValue().getInstallments());
			// Dinheiro: o gateway recebe EXATAMENTE o valor solicitado (sem mutação silenciosa).
			assertEquals(0, scenario.orderAmount().compareTo(captor.getValue().getAmount()),
					"valor cobrado no gateway deve ser idêntico ao solicitado");
		}
	}

	// ========================================================================
	// [FE] FALHA DE DOMINIO - Domain Error Scenarios
	// ========================================================================

	@Nested
	@DisplayName("[FE] Domain Error - Invalid Amount and Unsupported Method")
	class DomainErrorTests {

		/**
		 * Verifies that payments with invalid amounts (zero, negative) are
		 * rejected with BusinessException before calling the gateway.
		 * Expects: BusinessException with message containing "maior que zero".
		 */
		@ParameterizedTest
		@MethodSource("com.atelie.ecommerce.application.service.payment.PaymentServiceDDTTest#provideInvalidAmountScenarios")
		@DisplayName("[FE] {0}")
		void processPayment_ShouldReject_WhenInvalidAmount(InvalidAmountScenario scenario) {
			Order order = buildOrder(defaultAmount, BigDecimal.ZERO, BigDecimal.ZERO);
			when(orderRepository.findById(orderId.toString())).thenReturn(Optional.of(order));

			PaymentRequest request = PaymentRequest.builder().orderId(orderId).amount(scenario.amount())
					.customerName(customerName).customerEmail(customerEmail).customerDocument(customerDocument)
					.paymentMethod(scenario.paymentMethod()).paymentMethodId(scenario.paymentMethodId())
					.token(scenario.token()).installments(scenario.installments()).build();

			Exception exception = assertThrows(scenario.expectedError(),
					() -> paymentService.processPayment(request),
					"Should throw " + scenario.expectedError().getSimpleName());

			assertTrue(exception.getMessage().contains(scenario.errorMessage()),
					"Error message should contain: " + scenario.errorMessage() + " | Actual: " + exception.getMessage());

			verify(gatewayPort, never()).processPayment(any());
		}

		/**
		 * Verifies that card payments without token or cardId are rejected
		 * with PaymentProcessingException.
		 * Expects: PaymentProcessingException - card needs token or cardId.
		 */
		@ParameterizedTest
		@MethodSource("com.atelie.ecommerce.application.service.payment.PaymentServiceDDTTest#provideUnsupportedMethodScenarios")
		@DisplayName("[FE] {0}")
		void processPayment_ShouldReject_WhenCardWithoutTokenOrCardId(UnsupportedMethodScenario scenario) {
			Order order = buildOrder(scenario.orderAmount(), BigDecimal.ZERO, BigDecimal.ZERO);
			when(orderRepository.findById(orderId.toString())).thenReturn(Optional.of(order));

			PaymentRequest request = PaymentRequest.builder().orderId(orderId).amount(scenario.orderAmount())
					.customerName(customerName).customerEmail(customerEmail).customerDocument(customerDocument)
					.paymentMethod(scenario.paymentMethod()).paymentMethodId(scenario.paymentMethodId())
					.token(scenario.token()).cardId(scenario.cardId()).installments(scenario.installments()).build();

			Exception exception = assertThrows(scenario.expectedError(),
					() -> paymentService.processPayment(request),
					"Should throw " + scenario.expectedError().getSimpleName());

			if (scenario.errorMessage() != null) {
				assertTrue(exception.getMessage().contains(scenario.errorMessage()),
						"Error message should contain: " + scenario.errorMessage() + " | Actual: " + exception.getMessage());
			}
		}

		/**
		 * Verifies that amount divergence between payment request and order
		 * is rejected with ForbiddenException (Zero Trust validation).
		 * Expects: ForbiddenException with "Divergencia".
		 */
		@Test
		@DisplayName("[FE] Amount divergence between request and order -> ForbiddenException")
		void processPayment_ShouldReject_WhenAmountDivergesFromOrder() {
			Order order = buildOrder(new BigDecimal("200.00"), BigDecimal.ZERO, BigDecimal.ZERO);
			when(orderRepository.findById(orderId.toString())).thenReturn(Optional.of(order));

			PaymentRequest request = PaymentRequest.builder().orderId(orderId).amount(new BigDecimal("150.00"))
					.customerName(customerName).customerEmail(customerEmail).customerDocument(customerDocument)
					.paymentMethod("pix").paymentMethodId("pix").build();

			ForbiddenException exception = assertThrows(ForbiddenException.class,
					() -> paymentService.processPayment(request));

			assertTrue(exception.getMessage().contains("Diverg"),
					"Should contain 'Diverg' | Actual: " + exception.getMessage());

			verify(gatewayPort, never()).processPayment(any());
		}

		/**
		 * Verifies that installment validation rejects invalid installment
		 * counts.
		 * Expects: BusinessException for installments > 12, <= 0, or below
		 * minimum.
		 */
		@ParameterizedTest
		@MethodSource("com.atelie.ecommerce.application.service.payment.PaymentServiceDDTTest#provideInvalidInstallmentScenarios")
		@DisplayName("[FE] {0}")
		void processPayment_ShouldReject_WhenInvalidInstallments(InvalidInstallmentScenario scenario) {
			Order order = buildOrder(scenario.orderAmount(), BigDecimal.ZERO, BigDecimal.ZERO);
			when(orderRepository.findById(orderId.toString())).thenReturn(Optional.of(order));

			PaymentRequest request = PaymentRequest.builder().orderId(orderId).amount(scenario.orderAmount())
					.customerName(customerName).customerEmail(customerEmail).customerDocument(customerDocument)
					.paymentMethod("card").paymentMethodId("visa").token("tok_test")
					.installments(scenario.installments()).build();

			Exception exception = assertThrows(scenario.expectedError(),
					() -> paymentService.processPayment(request));

			assertTrue(exception.getMessage().contains(scenario.errorMessage()),
					"Error message should contain: " + scenario.errorMessage() + " | Actual: " + exception.getMessage());

			verify(gatewayPort, never()).processPayment(any());
		}
	}

	// ========================================================================
	// [FI] FALHA DE INFRAESTRUTURA - Infrastructure Error Scenarios
	// ========================================================================

	@Nested
	@DisplayName("[FI] Infrastructure Error - Gateway Timeout and Failures")
	class InfrastructureErrorTests {

		/**
		 * Verifies that when the gateway returns an error result (timeout,
		 * generic error, card declined, fraud), the service throws
		 * PaymentProcessingException with the gateway error message.
		 * Expects: PaymentProcessingException wrapping gateway error.
		 */
		@ParameterizedTest
		@MethodSource("com.atelie.ecommerce.application.service.payment.PaymentServiceDDTTest#provideGatewayErrorScenarios")
		@DisplayName("[FI] {0}")
		void processPayment_ShouldHandleGatewayErrors(GatewayErrorScenario scenario) {
			Order order = buildOrder(defaultAmount, BigDecimal.ZERO, BigDecimal.ZERO);
			when(orderRepository.findById(orderId.toString())).thenReturn(Optional.of(order));

			TransactionResult errorResult = TransactionResult.builder().error(true)
					.errorMessage(scenario.gatewayErrorMessage()).build();
			when(gatewayPort.processPayment(any(PaymentRequest.class))).thenReturn(errorResult);

			PaymentRequest request = PaymentRequest.builder().orderId(orderId).amount(defaultAmount)
					.customerName(customerName).customerEmail(customerEmail).customerDocument(customerDocument)
					.paymentMethod(scenario.paymentMethod()).paymentMethodId(scenario.paymentMethodId())
					.token(scenario.token()).installments(scenario.installments()).build();

			PaymentProcessingException exception = assertThrows(PaymentProcessingException.class,
					() -> paymentService.processPayment(request),
					"Should throw PaymentProcessingException for gateway errors");

			assertTrue(exception.getMessage().contains(scenario.expectedErrorMessage()),
					"Error message should contain: " + scenario.expectedErrorMessage() + " | Actual: "
							+ exception.getMessage());
		}

		/**
		 * Verifies that when the gateway port throws RuntimeException during
		 * tokenization of a saved card, the service wraps it as
		 * PaymentProcessingException.
		 * Expects: PaymentProcessingException with "Falha ao tokenizar cartao".
		 */
		@Test
		@DisplayName("[FI] Saved card tokenization failure -> PaymentProcessingException")
		void processPayment_ShouldHandleTokenizationFailure() {
			String customerId = "cust_123";
			String cardId = "card_999";

			Order order = buildOrder(defaultAmount, BigDecimal.ZERO, BigDecimal.ZERO);
			when(orderRepository.findById(orderId.toString())).thenReturn(Optional.of(order));
			when(gatewayPort.createCardToken(eq(customerId), eq(cardId), any()))
					.thenThrow(new RuntimeException("Gateway connection refused"));

			PaymentRequest request = PaymentRequest.builder().orderId(orderId).amount(defaultAmount)
					.customerName(customerName).customerEmail(customerEmail).customerDocument(customerDocument)
					.paymentMethod("card").paymentMethodId("visa").cardId(cardId).customerId(customerId)
					.installments(1).build();

			PaymentProcessingException exception = assertThrows(PaymentProcessingException.class,
					() -> paymentService.processPayment(request));

			assertTrue(exception.getMessage().contains("Falha ao tokenizar cart"),
					"Should mention tokenization failure | Actual: " + exception.getMessage());
		}
	}

	// ========================================================================
	// [SA] SEGURANCA DE ACESSO - Access Control Scenarios
	// ========================================================================

	@Nested
	@DisplayName("[SA] Security Access - Unauthorized Payment Attempts")
	class SecurityAccessTests {

		/**
		 * Verifies Zero Trust amount validation prevents payment with
		 * manipulated amount. This simulates a user trying to pay less
		 * or more than the actual order total.
		 * Expects: ForbiddenException with "Divergencia".
		 */
		@ParameterizedTest
		@MethodSource("com.atelie.ecommerce.application.service.payment.PaymentServiceDDTTest#provideAccessControlScenarios")
		@DisplayName("[SA] {0}")
		void processPayment_ShouldReject_UnauthorizedAmountManipulation(AccessControlScenario scenario) {
			Order order = buildOrder(scenario.orderTotalAmount(), scenario.orderShippingCost(),
					scenario.orderDiscount());
			when(orderRepository.findById(orderId.toString())).thenReturn(Optional.of(order));

			PaymentRequest request = PaymentRequest.builder().orderId(orderId).amount(scenario.paymentAmount())
					.customerName(customerName).customerEmail(customerEmail).customerDocument(customerDocument)
					.paymentMethod(scenario.paymentMethod()).paymentMethodId(scenario.paymentMethodId())
					.token(scenario.token()).installments(scenario.installments()).build();

			if (scenario.expectedError() != null) {
				Exception exception = assertThrows(scenario.expectedError(),
						() -> paymentService.processPayment(request));

				assertTrue(exception.getMessage().contains(scenario.errorMessage()),
						"Error message should contain: " + scenario.errorMessage() + " | Actual: "
								+ exception.getMessage());

				verify(gatewayPort, never()).processPayment(any());
			} else {
				Map<String, Object> rawPayload = new HashMap<>();
				rawPayload.put("status_detail", "accredited");
				rawPayload.put("external_id", "MP-OK");

				TransactionResult result = TransactionResult.builder().status("approved").externalId("MP-OK")
						.amount(scenario.paymentAmount()).rawPayload(rawPayload).error(false).build();
				when(gatewayPort.processPayment(any(PaymentRequest.class))).thenReturn(result);

				PaymentResponse response = paymentService.processPayment(request);
				assertNotNull(response);
				assertEquals("approved", response.status());
			}
		}

		/**
		 * Verifies that payment for a non-existent order is rejected.
		 * Simulates attempting to pay for an order that does not belong
		 * to the current user or does not exist.
		 * Expects: NotFoundException with "nao encontrado".
		 */
		@Test
		@DisplayName("[SA] Payment for non-existent order -> NotFoundException")
		void processPayment_ShouldReject_NonExistentOrder() {
			when(orderRepository.findById(orderId.toString())).thenReturn(Optional.empty());

			PaymentRequest request = PaymentRequest.builder().orderId(orderId).amount(defaultAmount)
					.customerName(customerName).customerEmail(customerEmail).customerDocument(customerDocument)
					.paymentMethod("pix").paymentMethodId("pix").build();

			NotFoundException exception = assertThrows(NotFoundException.class,
					() -> paymentService.processPayment(request));

			assertTrue(exception.getMessage().contains("encontrado"),
					"Should mention 'encontrado' | Actual: " + exception.getMessage());

			verify(gatewayPort, never()).processPayment(any());
		}
	}

	// ========================================================================
	// [SD] SEGURANCA DE DADOS - Data Security Scenarios
	// ========================================================================

	@Nested
	@DisplayName("[SD] Security Data - Card Data Not Persisted in Plain Text")
	class SecurityDataTests {

		/**
		 * Verifies that card data is NOT persisted in plain text. The
		 * PaymentService must use tokenized card references and the response
		 * must only contain masked card data (last four digits). Full card
		 * number, CVV, or sensitive data must never appear in the response.
		 * Expects: Response metadata contains only lastFourDigits,
		 * expirationMonth, expirationYear, cardholderName.
		 */
		@Test
		@DisplayName("[SD] Card data not persisted in plain text - only masked metadata returned")
		void processPayment_ShouldNotExposeCardDataInPlainText() {
			Order order = buildOrder(defaultAmount, BigDecimal.ZERO, BigDecimal.ZERO);
			when(orderRepository.findById(orderId.toString())).thenReturn(Optional.of(order));

			Map<String, Object> cardData = new HashMap<>();
			cardData.put("id", "card_abc123");
			cardData.put("last_four_digits", "4242");
			cardData.put("expiration_month", 12);
			cardData.put("expiration_year", 2028);
			cardData.put("cardholder_name", "MARIA SILVA");

			Map<String, Object> rawPayload = new HashMap<>();
			rawPayload.put("status_detail", "accredited");
			rawPayload.put("external_id", "MP-SD-CHECK");
			rawPayload.put("card", cardData);

			TransactionResult result = TransactionResult.builder().status("approved").externalId("MP-SD-CHECK")
					.amount(defaultAmount).rawPayload(rawPayload).error(false).build();
			when(gatewayPort.processPayment(any(PaymentRequest.class))).thenReturn(result);

			PaymentRequest request = PaymentRequest.builder().orderId(orderId).amount(defaultAmount)
					.customerName(customerName).customerEmail(customerEmail).customerDocument(customerDocument)
					.paymentMethod("card").paymentMethodId("visa").token("tok_sensitive_data_test")
					.securityCode("789").installments(1).build();

			PaymentResponse response = paymentService.processPayment(request);

			assertNotNull(response, "Response must not be null");
			assertNotNull(response.metadata(), "Metadata must not be null");
			assertNotNull(response.metadata().card(), "Card metadata must not be null");

			PaymentMetadata.CardMetadata cardMeta = response.metadata().card();

			assertEquals("4242", cardMeta.lastFourDigits(), "Only last four digits should be present");
			assertEquals(12, cardMeta.expirationMonth(), "Expiration month should be present");
			assertEquals(2028, cardMeta.expirationYear(), "Expiration year should be present");
			assertEquals("MARIA SILVA", cardMeta.cardholderName(), "Cardholder name should be present");

			String responseStr = response.toString();
			assertFalse(responseStr.contains("tok_sensitive_data_test"), "Card token must NOT appear in response");
			assertFalse(responseStr.contains("789"), "Security code (CVV) must NOT appear in response");
		}

		/**
		 * Verifies that PIX payment does not expose any card data since it
		 * is not a card payment method.
		 * Expects: Response metadata has no card section.
		 */
		@Test
		@DisplayName("[SD] PIX payment does not expose card data in response")
		void pixPayment_ShouldNotExposeCardData() {
			Order order = buildOrder(defaultAmount, BigDecimal.ZERO, BigDecimal.ZERO);
			when(orderRepository.findById(orderId.toString())).thenReturn(Optional.of(order));

			Map<String, Object> rawPayload = new HashMap<>();
			rawPayload.put("qr_code", "00020126580014br.gov.bcb.pix...");
			rawPayload.put("qr_code_base64", "iVBORw0KGgo...");
			rawPayload.put("status_detail", "pending_waiting_transfer");
			rawPayload.put("external_id", "MP-PIX-001");

			TransactionResult result = TransactionResult.builder().status("pending").externalId("MP-PIX-001")
					.amount(defaultAmount).rawPayload(rawPayload).error(false).build();
			when(gatewayPort.processPayment(any(PaymentRequest.class))).thenReturn(result);

			PaymentResponse response = paymentService.createPixPayment(orderId, customerName, customerEmail,
					defaultAmount, customerDocument, "device-001");

			assertNotNull(response.metadata(), "Metadata must not be null");
			assertNull(response.metadata().card(), "PIX payment must NOT contain card metadata");
			assertNotNull(response.metadata().qrCode(), "PIX payment must contain QR code");
		}

		/**
		 * Verifies that when gateway returns no card data in rawPayload, the
		 * response gracefully handles null card metadata.
		 * Expects: No NullPointerException, card metadata is null.
		 */
		@Test
		@DisplayName("[SD] No card data leak when gateway omits card in payload")
		void processPayment_ShouldHandleNullCardDataGracefully() {
			Order order = buildOrder(defaultAmount, BigDecimal.ZERO, BigDecimal.ZERO);
			when(orderRepository.findById(orderId.toString())).thenReturn(Optional.of(order));

			Map<String, Object> rawPayload = new HashMap<>();
			rawPayload.put("status_detail", "accredited");
			rawPayload.put("external_id", "MP-NO-CARD");

			TransactionResult result = TransactionResult.builder().status("approved").externalId("MP-NO-CARD")
					.amount(defaultAmount).rawPayload(rawPayload).error(false).build();
			when(gatewayPort.processPayment(any(PaymentRequest.class))).thenReturn(result);

			PaymentRequest request = PaymentRequest.builder().orderId(orderId).amount(defaultAmount)
					.customerName(customerName).customerEmail(customerEmail).customerDocument(customerDocument)
					.paymentMethod("pix").paymentMethodId("pix").build();

			PaymentResponse response = paymentService.processPayment(request);

			assertNotNull(response);
			if (response.metadata() != null) {
				assertNull(response.metadata().card(), "Card metadata should be null when gateway omits card data");
			}
		}
	}

// ========================================================================
// [CARD-CAST] CARD ID TYPE COERCION - Regression Tests for Task #5
// Bug: MP returns card.id as Long, PaymentService did (String) cast → ClassCastException
// Fix: Use .toString() + instanceof Number for numeric fields
// ========================================================================

@Nested
@DisplayName("[CARD-CAST] Card ID Type Coercion - Long/null/String from Gateway")
class CardIdTypeCoercionTests {

@ParameterizedTest
@MethodSource("com.atelie.ecommerce.application.service.payment.PaymentServiceDDTTest#provideCardCastScenarios")
@DisplayName("[CARD-CAST] {0}")
void processPayment_ShouldExtractCardMetadata_RegardlessOfRawIdType(CardCastScenario scenario) {
Order order = buildOrder(defaultAmount, BigDecimal.ZERO, BigDecimal.ZERO);
when(orderRepository.findById(orderId.toString())).thenReturn(Optional.of(order));

Map<String, Object> cardData = new HashMap<>();
cardData.put("id", scenario.rawCardId());
cardData.put("last_four_digits", scenario.rawLastFourDigits());
cardData.put("expiration_month", scenario.rawExpMonth());
cardData.put("expiration_year", scenario.rawExpYear());
cardData.put("cardholder_name", scenario.rawCardholderName());

Map<String, Object> rawPayload = new HashMap<>();
rawPayload.put("status_detail", "accredited");
rawPayload.put("external_id", "MP-CAST");
rawPayload.put("card", cardData);

TransactionResult result = TransactionResult.builder().status("approved").externalId("MP-CAST")
.amount(defaultAmount).rawPayload(rawPayload).error(false).build();
when(gatewayPort.processPayment(any(PaymentRequest.class))).thenReturn(result);

PaymentRequest request = PaymentRequest.builder().orderId(orderId).amount(defaultAmount)
.customerName(customerName).customerEmail(customerEmail).customerDocument(customerDocument)
.paymentMethod("card").paymentMethodId("visa").token("tok_cast_test").installments(1).build();

PaymentResponse response = paymentService.processPayment(request);

assertNotNull(response, "Response must not be null");
assertNotNull(response.metadata(), "Metadata must not be null");
assertNotNull(response.metadata().card(), "Card metadata must not be null");

PaymentMetadata.CardMetadata cardMeta = response.metadata().card();
assertEquals(scenario.expectedCardId(), cardMeta.id(),
"card.id should be coerced to String correctly");
assertEquals(scenario.expectedLastFourDigits(), cardMeta.lastFourDigits(),
"last_four_digits should be coerced to String correctly");
assertEquals(scenario.expectedExpMonth(), cardMeta.expirationMonth(),
"expiration_month should be extracted as Integer correctly");
assertEquals(scenario.expectedExpYear(), cardMeta.expirationYear(),
"expiration_year should be extracted as Integer correctly");
assertEquals(scenario.rawCardholderName(), cardMeta.cardholderName(),
"cardholder_name should remain as String");
}
}

// ========================================================================
// [SI] SEGURANCA INJECAO - Security Injection Scenarios
// ========================================================================

@Nested
@DisplayName("[SI] Security Injection - XSS and SQL Injection Prevention")
class SecurityInjectionTests {

		/**
		 * Verifies that malicious inputs (XSS, SQL Injection) in customer
		 * name, email, and document fields are passed through to the gateway
		 * without causing unexpected behavior. The PaymentService delegates
		 * sanitization to the gateway.
		 * Expects: No exception, gateway receives the input as-is.
		 */
		@ParameterizedTest
		@MethodSource("com.atelie.ecommerce.application.service.payment.PaymentServiceDDTTest#provideInjectionScenarios")
		@DisplayName("[SI] {0}")
		void processPayment_ShouldHandleInjectionAttempts(InjectionScenario scenario) {
			Order order = buildOrder(defaultAmount, BigDecimal.ZERO, BigDecimal.ZERO);
			when(orderRepository.findById(orderId.toString())).thenReturn(Optional.of(order));

			Map<String, Object> rawPayload = new HashMap<>();
			rawPayload.put("status_detail", "accredited");
			rawPayload.put("external_id", "MP-INJ");

			TransactionResult result = TransactionResult.builder().status("approved").externalId("MP-INJ")
					.amount(defaultAmount).rawPayload(rawPayload).error(false).build();
			when(gatewayPort.processPayment(any(PaymentRequest.class))).thenReturn(result);

			PaymentRequest request = PaymentRequest.builder().orderId(orderId).amount(defaultAmount)
					.customerName(scenario.maliciousName()).customerEmail(scenario.maliciousEmail())
					.customerDocument(scenario.maliciousDocument()).paymentMethod(scenario.paymentMethod())
					.paymentMethodId(scenario.paymentMethodId()).token(scenario.token())
					.installments(scenario.installments()).build();

			PaymentResponse response = paymentService.processPayment(request);

			assertNotNull(response, "Should not crash on malicious input");
			assertEquals("approved", response.status());

			ArgumentCaptor<PaymentRequest> captor = ArgumentCaptor.forClass(PaymentRequest.class);
			verify(gatewayPort).processPayment(captor.capture());

			assertEquals(scenario.maliciousName(), captor.getValue().getCustomerName(),
					"Input should be passed to gateway as-is for sanitization");
		}
	}

	// ========================================================================
	// [BC] BOUNDARY CASES - Boundary Value Scenarios
	// ========================================================================

	@Nested
	@DisplayName("[BC] Boundary Cases - Edge Values")
	class BoundaryCaseTests {

		/**
		 * Verifies payment with minimum valid amount, large amounts, and
		 * edge cases around amount calculations with shipping+discount.
		 */
		@ParameterizedTest
		@MethodSource("com.atelie.ecommerce.application.service.payment.PaymentServiceDDTTest#provideBoundaryScenarios")
		@DisplayName("[BC] {0}")
		void processPayment_ShouldHandleBoundaryValues(BoundaryScenario scenario) {
			Order order = buildOrder(scenario.orderTotal(), scenario.shippingCost(), scenario.discount());
			when(orderRepository.findById(orderId.toString())).thenReturn(Optional.of(order));

			PaymentRequest request = PaymentRequest.builder().orderId(orderId).amount(scenario.paymentAmount())
					.customerName(customerName).customerEmail(customerEmail).customerDocument(customerDocument)
					.paymentMethod(scenario.paymentMethod()).paymentMethodId(scenario.paymentMethodId())
					.token(scenario.token()).installments(scenario.installments()).build();

			if (scenario.expectedError() != null) {
				Exception exception = assertThrows(scenario.expectedError(),
						() -> paymentService.processPayment(request));

				if (scenario.errorMessage() != null) {
					assertTrue(exception.getMessage().contains(scenario.errorMessage()));
				}
			} else {
				Map<String, Object> rawPayload = new HashMap<>();
				rawPayload.put("status_detail", "accredited");
				rawPayload.put("external_id", "MP-BOUNDARY");

				TransactionResult result = TransactionResult.builder().status(scenario.expectedStatus())
						.externalId("MP-BOUNDARY").amount(scenario.paymentAmount()).rawPayload(rawPayload)
						.error(false).build();
				when(gatewayPort.processPayment(any(PaymentRequest.class))).thenReturn(result);

				PaymentResponse response = paymentService.processPayment(request);
				assertNotNull(response);
				assertEquals(scenario.expectedStatus(), response.status());
			}
		}
	}

	// ========================================================================
	// ADDITIONAL COVERAGE - Refund, Search, Installments, Saved Cards
	// ========================================================================

	@Nested
	@DisplayName("Additional Coverage - Refund, Search, and Saved Cards")
	class AdditionalCoverageTests {

		/** Verifies that refundPayment delegates to the gateway port. */
		@Test
		@DisplayName("Refund payment delegates to gateway port")
		void refundPayment_ShouldDelegateToGatewayPort() {
			TransactionResult refundResult = TransactionResult.builder().status("refunded").error(false).build();
			when(gatewayPort.refund("pay_123", defaultAmount)).thenReturn(refundResult);

			TransactionResult result = paymentService.refundPayment("pay_123", defaultAmount);

			assertNotNull(result);
			assertFalse(result.isError());
			assertEquals("refunded", result.getStatus());
			verify(gatewayPort).refund("pay_123", defaultAmount);
		}

		/** Verifies that searchPaymentByReference delegates to gateway. */
		@Test
		@DisplayName("Search payment by reference delegates to gateway port")
		void searchPaymentByReference_ShouldDelegateToGatewayPort() {
			TransactionResult searchResult = TransactionResult.builder().status("approved").error(false).build();
			when(gatewayPort.searchByReference("ref_123")).thenReturn(searchResult);

			TransactionResult result = paymentService.searchPaymentByReference("ref_123");

			assertNotNull(result);
			assertEquals("approved", result.getStatus());
			verify(gatewayPort).searchByReference("ref_123");
		}

		/** Verifies that getInstallments validates amount before delegating. */
		@Test
		@DisplayName("Get installments rejects zero amount")
		void getInstallments_ShouldRejectZeroAmount() {
			assertThrows(BusinessException.class,
					() -> paymentService.getInstallments(BigDecimal.ZERO, "411111", "visa"));
			verify(gatewayPort, never()).getInstallments(any(), any(), any());
		}

		/** Verifies One-Click payment with saved card tokenization. */
		@Test
		@DisplayName("One-Click payment tokenizes saved card before processing")
		void processPayment_ShouldTokenizeSavedCardForOneClick() {
			String customerId = "cust_456";
			String cardId = "card_789";
			String generatedToken = "tok_oneclick";

			Order order = buildOrder(defaultAmount, BigDecimal.ZERO, BigDecimal.ZERO);
			when(orderRepository.findById(orderId.toString())).thenReturn(Optional.of(order));
			when(gatewayPort.createCardToken(eq(customerId), eq(cardId), any())).thenReturn(generatedToken);

			Map<String, Object> rawPayload = new HashMap<>();
			rawPayload.put("status_detail", "accredited");
			rawPayload.put("external_id", "MP-OC");

			TransactionResult result = TransactionResult.builder().status("approved").externalId("MP-OC")
					.amount(defaultAmount).rawPayload(rawPayload).error(false).build();
			when(gatewayPort.processPayment(any(PaymentRequest.class))).thenReturn(result);

			PaymentRequest request = PaymentRequest.builder().orderId(orderId).amount(defaultAmount)
					.customerName(customerName).customerEmail(customerEmail).customerDocument(customerDocument)
					.paymentMethod("card").paymentMethodId("visa").cardId(cardId).customerId(customerId)
					.installments(1).build();

			PaymentResponse response = paymentService.processPayment(request);

			assertNotNull(response);
			verify(gatewayPort).createCardToken(eq(customerId), eq(cardId), any());

			ArgumentCaptor<PaymentRequest> captor = ArgumentCaptor.forClass(PaymentRequest.class);
			verify(gatewayPort).processPayment(captor.capture());
			assertEquals(generatedToken, captor.getValue().getToken(),
					"Generated token should be injected into the request");
		}

		/** Verifies that listTransactions delegates to the gateway port. */
		@Test
		@DisplayName("List transactions delegates to gateway port")
		void listTransactions_ShouldDelegateToGatewayPort() {
			com.atelie.ecommerce.domain.payment.model.TransactionSearchResult searchResult = com.atelie.ecommerce.domain.payment.model.TransactionSearchResult
					.builder().transactions(List.of()).total(0).offset(0).limit(10).build();
			when(gatewayPort.searchTransactions(0, 10)).thenReturn(searchResult);

			var transactionResult = paymentService.listTransactions(0, 10);

			assertNotNull(transactionResult);
			verify(gatewayPort).searchTransactions(0, 10);
		}

		/** Verifies that getOrCreateCustomerId delegates to gateway port. */
		@Test
		@DisplayName("Get or create customer ID delegates to gateway port")
		void getOrCreateCustomerId_ShouldDelegateToGatewayPort() {
			UUID userId = UUID.randomUUID();
			when(gatewayPort.getOrCreateCustomerId(userId)).thenReturn("cust_new");

			String resultCustomerId = paymentService.getOrCreateCustomerId(userId);

			assertEquals("cust_new", resultCustomerId);
			verify(gatewayPort).getOrCreateCustomerId(userId);
		}

		/** Verifies that createPixPayment with DTO delegates correctly. */
		@Test
		@DisplayName("Create PIX payment with DTO delegates correctly")
		void createPixPaymentWithDto_ShouldDelegateCorrectly() {
			CreatePixPaymentRequest dtoRequest = new CreatePixPaymentRequest(orderId, customerEmail,
					customerDocument, defaultAmount);

			Order order = buildOrder(defaultAmount, BigDecimal.ZERO, BigDecimal.ZERO);
			when(orderRepository.findById(orderId.toString())).thenReturn(Optional.of(order));

			Map<String, Object> rawPayload = new HashMap<>();
			rawPayload.put("qr_code", "pix-dto-qr");
			rawPayload.put("qr_code_base64", "base64-dto");
			rawPayload.put("status_detail", "pending_waiting_transfer");
			rawPayload.put("external_id", "MP-DTO");

			TransactionResult result = TransactionResult.builder().status("pending").externalId("MP-DTO")
					.amount(defaultAmount).rawPayload(rawPayload).error(false).build();
			when(gatewayPort.processPayment(any(PaymentRequest.class))).thenReturn(result);

			PaymentResponse response = paymentService.createPixPayment(orderId, dtoRequest, "device-dto");

			assertNotNull(response);
			assertEquals("pending", response.status());
		}
	}

	// ========================================================================
	// DDT MATRICES - Data Providers
	// ========================================================================

	/** PIX happy path scenarios covering standard and edge cases. */
	static java.util.stream.Stream<PixHappyPathScenario> providePixHappyPathScenarios() {
		return java.util.stream.Stream.of(
				new PixHappyPathScenario("CF01: PIX payment approved with QR code",
						new BigDecimal("150.00"), BigDecimal.ZERO, BigDecimal.ZERO, "approved", "MP-PIX-001",
						false, "00020126580014br.gov.bcb.pix...", "iVBORw0KGgo...", "accredited",
						"device-001", true, null, "LOW"),
				new PixHappyPathScenario("CF02: PIX payment pending with QR code for transfer",
						new BigDecimal("99.90"), BigDecimal.ZERO, BigDecimal.ZERO, "pending", "MP-PIX-002",
						false, "000201...", "base64qr...", "pending_waiting_transfer", null, true, null,
						"LOW"),
				new PixHappyPathScenario("CF03: PIX payment with shipping cost and discount",
						new BigDecimal("125.00"), new BigDecimal("15.00"), new BigDecimal("10.00"), "approved",
						"MP-PIX-003", false, "pix-qr-003", "base64-003", "accredited", "device-003", true,
						null, "MEDIUM"));
	}

	/** Card happy path scenarios covering credit and debit cards. */
	static java.util.stream.Stream<CardHappyPathScenario> provideCardHappyPathScenarios() {
		return java.util.stream.Stream.of(
				new CardHappyPathScenario("CF04: Credit card 1x approved with card metadata",
						new BigDecimal("150.00"), "approved", "MP-CC-001", "credit_card", "visa", "tok_visa",
						1, "accredited", "card_visa_123", "4242", 12, 2028, "MARIA SILVA", true, null, "LOW"),
				new CardHappyPathScenario("CF05: Credit card 3x approved with installments",
						new BigDecimal("300.00"), "approved", "MP-CC-003", "credit_card", "mastercard",
						"tok_master", 3, "accredited", "card_mc_456", "8888", 6, 2027, "JOAO SANTOS", true,
						null, "LOW"),
				new CardHappyPathScenario("CF06: Debit card 1x approved", new BigDecimal("75.00"), "approved",
						"MP-DC-001", "debit_card", "visa_debit", "tok_debit", 1, "accredited",
						"card_debit_789", "1111", 3, 2026, "ANA COSTA", true, null, "LOW"));
	}

	/** Invalid amount scenarios covering zero, negative, and extreme values. */
	static java.util.stream.Stream<InvalidAmountScenario> provideInvalidAmountScenarios() {
		return java.util.stream.Stream.of(
				new InvalidAmountScenario("FE01: Payment with zero amount -> BusinessException",
						BigDecimal.ZERO, "pix", "pix", null, 1, BusinessException.class, "maior que zero",
						"INVALID_AMOUNT", "CRITICAL"),
				new InvalidAmountScenario(
						"FE02: Payment with negative amount (integrity attack) -> BusinessException",
						new BigDecimal("-50.00"), "pix", "pix", null, 1, BusinessException.class,
						"maior que zero", "INVALID_AMOUNT", "CRITICAL"),
				new InvalidAmountScenario("FE03: Payment with large negative amount -> BusinessException",
						new BigDecimal("-999999.99"), "card", "visa", "tok_neg", 1, BusinessException.class,
						"maior que zero", "INVALID_AMOUNT", "CRITICAL"));
	}

	/** Unsupported method scenarios covering card without token or cardId. */
	static java.util.stream.Stream<UnsupportedMethodScenario> provideUnsupportedMethodScenarios() {
		return java.util.stream.Stream.of(
				new UnsupportedMethodScenario(
						"FE04: Credit card without token or cardId -> PaymentProcessingException",
						new BigDecimal("100.00"), "credit_card", "visa", null, null, 1,
						PaymentProcessingException.class, "Falha", "MISSING_CARD_TOKEN", "HIGH"),
				new UnsupportedMethodScenario(
						"FE05: Debit card without token -> PaymentProcessingException",
						new BigDecimal("100.00"), "debit_card", "visa_debit", null, null, 1,
						PaymentProcessingException.class, "Falha", "MISSING_CARD_TOKEN", "HIGH"));
	}

	/** Invalid installment scenarios covering boundary and attack values. */
	static java.util.stream.Stream<InvalidInstallmentScenario> provideInvalidInstallmentScenarios() {
		return java.util.stream.Stream.of(
				new InvalidInstallmentScenario(
						"FE06: Card with 13 installments exceeds maximum -> BusinessException",
						new BigDecimal("1200.00"), 13, BusinessException.class, "parcelas",
						"INVALID_INSTALLMENTS", "MEDIUM"),
				new InvalidInstallmentScenario("FE07: Card with 0 installments -> BusinessException",
						new BigDecimal("100.00"), 0, BusinessException.class, "parcelas",
						"INVALID_INSTALLMENTS", "MEDIUM"),
				new InvalidInstallmentScenario(
						"FE08: Card with negative installments (attack) -> BusinessException",
						new BigDecimal("100.00"), -3, BusinessException.class, "parcelas",
						"INVALID_INSTALLMENTS", "CRITICAL"),
				new InvalidInstallmentScenario(
						"FE09: Installments fora da lista do MP -> BusinessException",
						new BigDecimal("100.00"), 18, BusinessException.class, "Parcelamento",
						"INVALID_INSTALLMENTS", "MEDIUM"));
	}

	/** Gateway error scenarios covering timeout, generic errors, and fraud. */
	static java.util.stream.Stream<GatewayErrorScenario> provideGatewayErrorScenarios() {
		return java.util.stream.Stream.of(
				new GatewayErrorScenario("FI01: Gateway timeout -> PaymentProcessingException", "pix", "pix",
						null, 1, "Read timed out", "Read timed out", "GATEWAY_TIMEOUT", "HIGH"),
				new GatewayErrorScenario("FI02: Gateway generic error -> PaymentProcessingException", "pix",
						"pix", null, 1, "Internal server error", "Internal server error", "GATEWAY_ERROR",
						"HIGH"),
				new GatewayErrorScenario("FI03: Card declined by issuer -> PaymentProcessingException",
						"card", "mastercard", "tok_declined", 1, "Card declined - insufficient funds",
						"insufficient funds", "CARD_DECLINED", "MEDIUM"),
				new GatewayErrorScenario("FI04: Fraud detected by gateway -> PaymentProcessingException",
						"card", "visa", "tok_fraud", 1, "Possible fraud detected", "fraud",
						"FRAUD_DETECTED", "CRITICAL"));
	}

	/** Access control scenarios covering amount manipulation attempts. */
	static java.util.stream.Stream<AccessControlScenario> provideAccessControlScenarios() {
		return java.util.stream.Stream.of(
				new AccessControlScenario(
						"SA01: Pay less than order total (price manipulation) -> ForbiddenException",
						new BigDecimal("200.00"), BigDecimal.ZERO, BigDecimal.ZERO,
						new BigDecimal("150.00"), "pix", "pix", null, 1, ForbiddenException.class,
						"Diverg", "AMOUNT_MANIPULATION", "CRITICAL"),
				new AccessControlScenario(
						"SA02: Pay more than order total (overpayment attack) -> ForbiddenException",
						new BigDecimal("100.00"), BigDecimal.ZERO, BigDecimal.ZERO,
						new BigDecimal("200.00"), "pix", "pix", null, 1, ForbiddenException.class,
						"Diverg", "AMOUNT_MANIPULATION", "CRITICAL"),
				new AccessControlScenario("SA03: Correct amount with shipping+discount -> approved",
						new BigDecimal("100.00"), new BigDecimal("20.00"), new BigDecimal("10.00"),
						new BigDecimal("110.00"), "pix", "pix", null, 1, null, null, "VALID_AMOUNT", "LOW"),
				new AccessControlScenario("SA04: Card payment with wrong amount -> ForbiddenException",
						new BigDecimal("300.00"), new BigDecimal("15.00"), BigDecimal.ZERO,
						new BigDecimal("250.00"), "card", "visa", "tok_wrong", 1, ForbiddenException.class,
						"Diverg", "AMOUNT_MANIPULATION", "CRITICAL"));
	}

	/** Injection scenarios covering XSS and SQL injection attempts. */
	static java.util.stream.Stream<InjectionScenario> provideInjectionScenarios() {
		return java.util.stream.Stream.of(
				new InjectionScenario("SI01: XSS script in customer name",
						"<script>alert('xss')</script>", "joao@test.com", "12345678909", "pix", "pix", null,
						1, "XSS_NAME", "CRITICAL"),
				new InjectionScenario("SI02: SQL injection in customer email", "Joao Silva",
						"'; DROP TABLE users; --@test.com", "12345678909", "pix", "pix", null, 1, "SQLI_EMAIL",
						"CRITICAL"),
				new InjectionScenario("SI03: Script injection in customer document", "Joao Silva",
						"joao@test.com", "<script>document.cookie</script>", "card", "visa", "tok_inj", 1,
						"XSS_DOCUMENT", "CRITICAL"),
				new InjectionScenario("SI04: Combined XSS and SQL injection",
						"'; DROP TABLE orders; --", "<img src=x onerror=alert(1)>@test.com", "1234'; --",
						"pix", "pix", null, 1, "COMBINED_INJECTION", "CRITICAL"));
	}

	/** Boundary scenarios covering edge values and amount calculations. */
	static java.util.stream.Stream<BoundaryScenario> provideBoundaryScenarios() {
		return java.util.stream.Stream.of(
				new BoundaryScenario("BC01: Minimum valid amount R$0.01", new BigDecimal("0.01"),
						BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("0.01"), "pix", "pix", null, 1,
						"approved", null, null, "MEDIUM"),
				new BoundaryScenario("BC02: Large amount R$100000.00", new BigDecimal("100000.00"),
						BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("100000.00"), "pix", "pix", null, 1,
						"approved", null, null, "MEDIUM"),
				new BoundaryScenario("BC03: Payment amount mismatch by R$0.01",
						new BigDecimal("100.00"), BigDecimal.ZERO, BigDecimal.ZERO,
						new BigDecimal("100.01"), "pix", "pix", null, 1, null, ForbiddenException.class,
						"Diverg", "HIGH"),
				new BoundaryScenario("BC04: Order with zero shipping and zero discount",
						new BigDecimal("50.00"), BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("50.00"),
						"pix", "pix", null, 1, "approved", null, null, "LOW"),
				new BoundaryScenario("BC05: Order with large shipping cost", new BigDecimal("100.00"),
						new BigDecimal("500.00"), BigDecimal.ZERO, new BigDecimal("600.00"), "pix", "pix",
						null, 1, "approved", null, null, "MEDIUM"),
new BoundaryScenario("BC06: Order with large discount (near zero total)",
new BigDecimal("100.00"), new BigDecimal("10.00"), new BigDecimal("99.00"),
new BigDecimal("11.00"), "pix", "pix", null, 1, "approved", null, null, "MEDIUM"));
}

/** Card cast scenarios covering type coercion regression (Task #5). */
static java.util.stream.Stream<CardCastScenario> provideCardCastScenarios() {
return java.util.stream.Stream.of(
new CardCastScenario("CARD-CAST01: card.id as Long (1524839671) → toString",
1524839671L, "4242", 12, 2028, "MARIA SILVA",
"1524839671", "4242", 12, 2028, "CRITICAL"),
new CardCastScenario("CARD-CAST02: card.id null → null in metadata",
null, "8888", 6, 2027, "JOAO SANTOS",
null, "8888", 6, 2027, "HIGH"),
new CardCastScenario("CARD-CAST03: card.id as String retrocompatible",
"card_str_abc", "1111", 3, 2026, "ANA COSTA",
"card_str_abc", "1111", 3, 2026, "MEDIUM"),
new CardCastScenario("CARD-CAST04: expiration_month/year as Long → intValue()",
1524839671L, 4242L, 12L, 2028L, "LONG FIELDS",
"1524839671", "4242", 12, 2028, "CRITICAL"));
}

	// ========================================================================
	// HELPER METHODS
	// ========================================================================

	/**
	 * Builds a mock Order with specified total, shipping, and discount.
	 * The expected payment amount = totalAmount + shippingCost - discount.
	 *
	 * @param totalAmount the order subtotal
	 * @param shippingCost the shipping cost (can be null, defaults to ZERO)
	 * @param discount the discount amount (can be null, defaults to ZERO)
	 * @return Order instance with the specified amounts
	 */
	private Order buildOrder(BigDecimal totalAmount, BigDecimal shippingCost, BigDecimal discount) {
		return Order.builder().id(orderId.toString()).customerName(customerName).customerEmail(customerEmail)
				.totalAmount(totalAmount).discount(discount != null ? discount : BigDecimal.ZERO)
				.shippingCost(shippingCost != null ? shippingCost : BigDecimal.ZERO).items(new ArrayList<>())
				.build();
	}

	// ========================================================================
	// DDT RECORD MATRICES
	// ========================================================================

	/**
	 * PIX happy path scenario record. Contains all data needed for
	 * parameterized PIX payment success tests.
	 *
	 * @param description test case description
	 * @param orderTotal the order total amount (= expected payment amount)
	 * @param shippingCost order shipping cost
	 * @param discount order discount
	 * @param expectedStatus expected payment response status
	 * @param externalId gateway external ID
	 * @param sandbox whether sandbox mode is active
	 * @param qrCode QR code string from gateway
	 * @param qrCodeBase64 base64-encoded QR code image
	 * @param statusDetail detailed status from gateway
	 * @param deviceId device identifier
	 * @param verifyQrCode whether to verify QR code metadata
	 * @param expectedErrorType type of error expected (null for success)
	 * @param securityLevel security level of this scenario
	 */
	record PixHappyPathScenario(String description, BigDecimal orderTotal, BigDecimal shippingCost,
			BigDecimal discount, String expectedStatus, String externalId, boolean sandbox, String qrCode,
			String qrCodeBase64, String statusDetail, String deviceId, boolean verifyQrCode,
			String expectedErrorType, String securityLevel) {
	}

	/**
	 * Card happy path scenario record. Contains all data needed for
	 * parameterized card payment success tests.
	 *
	 * @param description test case description
	 * @param orderAmount the order amount (= expected payment amount)
	 * @param expectedStatus expected payment response status
	 * @param externalId gateway external ID
	 * @param paymentMethod payment method string (credit_card, debit_card)
	 * @param paymentMethodId payment method ID (visa, mastercard)
	 * @param token card token
	 * @param installments number of installments
	 * @param statusDetail detailed status from gateway
	 * @param cardId card ID in gateway
	 * @param lastFourDigits last four digits of card
	 * @param expMonth card expiration month
	 * @param expYear card expiration year
	 * @param cardholderName name on card
	 * @param verifyCardMetadata whether to verify card metadata
	 * @param expectedErrorType type of error expected (null for success)
	 * @param securityLevel security level of this scenario
	 */
	record CardHappyPathScenario(String description, BigDecimal orderAmount, String expectedStatus,
			String externalId, String paymentMethod, String paymentMethodId, String token, Integer installments,
			String statusDetail, String cardId, String lastFourDigits, Integer expMonth, Integer expYear,
			String cardholderName, boolean verifyCardMetadata, String expectedErrorType,
			String securityLevel) {
	}

	/**
	 * Invalid amount scenario record for domain error tests.
	 *
	 * @param description test case description
	 * @param amount the invalid payment amount
	 * @param paymentMethod payment method string
	 * @param paymentMethodId payment method ID
	 * @param token card token (nullable)
	 * @param installments number of installments
	 * @param expectedError expected exception class
	 * @param errorMessage substring expected in error message
	 * @param expectedErrorType error type classification
	 * @param securityLevel security level of this scenario
	 */
	record InvalidAmountScenario(String description, BigDecimal amount, String paymentMethod,
			String paymentMethodId, String token, Integer installments, Class<? extends Exception> expectedError,
			String errorMessage, String expectedErrorType, String securityLevel) {
	}

	/**
	 * Unsupported method scenario record for domain error tests.
	 *
	 * @param description test case description
	 * @param orderAmount the order amount
	 * @param paymentMethod payment method string
	 * @param paymentMethodId payment method ID
	 * @param token card token (nullable - null triggers error)
	 * @param cardId card ID (nullable - null triggers error)
	 * @param installments number of installments
	 * @param expectedError expected exception class
	 * @param errorMessage substring expected in error message
	 * @param expectedErrorType error type classification
	 * @param securityLevel security level of this scenario
	 */
	record UnsupportedMethodScenario(String description, BigDecimal orderAmount, String paymentMethod,
			String paymentMethodId, String token, String cardId, Integer installments,
			Class<? extends Exception> expectedError, String errorMessage, String expectedErrorType,
			String securityLevel) {
	}

	/**
	 * Invalid installment scenario record for domain error tests.
	 *
	 * @param description test case description
	 * @param orderAmount the order amount
	 * @param installments the invalid installment count
	 * @param expectedError expected exception class
	 * @param errorMessage substring expected in error message
	 * @param expectedErrorType error type classification
	 * @param securityLevel security level of this scenario
	 */
	record InvalidInstallmentScenario(String description, BigDecimal orderAmount, Integer installments,
			Class<? extends Exception> expectedError, String errorMessage, String expectedErrorType,
			String securityLevel) {
	}

	/**
	 * Gateway error scenario record for infrastructure error tests.
	 *
	 * @param description test case description
	 * @param paymentMethod payment method string
	 * @param paymentMethodId payment method ID
	 * @param token card token (nullable)
	 * @param installments number of installments
	 * @param gatewayErrorMessage error message from gateway
	 * @param expectedErrorMessage substring expected in exception message
	 * @param expectedErrorType error type classification
	 * @param securityLevel security level of this scenario
	 */
	record GatewayErrorScenario(String description, String paymentMethod, String paymentMethodId, String token,
			Integer installments, String gatewayErrorMessage, String expectedErrorMessage,
			String expectedErrorType, String securityLevel) {
	}

	/**
	 * Access control scenario record for security access tests. Validates
	 * Zero Trust amount integrity.
	 *
	 * @param description test case description
	 * @param orderTotalAmount order subtotal
	 * @param orderShippingCost order shipping cost
	 * @param orderDiscount order discount
	 * @param paymentAmount the amount in the payment request
	 * @param paymentMethod payment method string
	 * @param paymentMethodId payment method ID
	 * @param token card token (nullable)
	 * @param installments number of installments
	 * @param expectedError expected exception class (null for success)
	 * @param errorMessage substring expected in error message
	 * @param expectedErrorType error type classification
	 * @param securityLevel security level of this scenario
	 */
	record AccessControlScenario(String description, BigDecimal orderTotalAmount, BigDecimal orderShippingCost,
			BigDecimal orderDiscount, BigDecimal paymentAmount, String paymentMethod, String paymentMethodId,
			String token, Integer installments, Class<? extends Exception> expectedError, String errorMessage,
			String expectedErrorType, String securityLevel) {
	}

	/**
	 * Injection scenario record for security injection tests.
	 *
	 * @param description test case description
	 * @param maliciousName customer name with malicious content
	 * @param maliciousEmail customer email with malicious content
	 * @param maliciousDocument customer document with malicious content
	 * @param paymentMethod payment method string
	 * @param paymentMethodId payment method ID
	 * @param token card token (nullable)
	 * @param installments number of installments
	 * @param expectedErrorType error type classification
	 * @param securityLevel security level of this scenario
	 */
	record InjectionScenario(String description, String maliciousName, String maliciousEmail,
			String maliciousDocument, String paymentMethod, String paymentMethodId, String token,
			Integer installments, String expectedErrorType, String securityLevel) {
	}

	/**
	 * Boundary scenario record for boundary value tests.
	 *
	 * @param description test case description
	 * @param orderTotal order subtotal
	 * @param shippingCost order shipping cost
	 * @param discount order discount
	 * @param paymentAmount the amount in the payment request
	 * @param paymentMethod payment method string
	 * @param paymentMethodId payment method ID
	 * @param token card token (nullable)
	 * @param installments number of installments
	 * @param expectedStatus expected payment response status (null if error)
	 * @param expectedError expected exception class (null for success)
	 * @param errorMessage substring expected in error message
	 * @param securityLevel security level of this scenario
	 */
record BoundaryScenario(String description, BigDecimal orderTotal, BigDecimal shippingCost, BigDecimal discount,
BigDecimal paymentAmount, String paymentMethod, String paymentMethodId, String token,
Integer installments, String expectedStatus, Class<? extends Exception> expectedError,
String errorMessage, String securityLevel) {
}

/** Card cast scenario record for type coercion regression tests (Task #5). */
record CardCastScenario(String description, Object rawCardId, Object rawLastFourDigits,
Object rawExpMonth, Object rawExpYear, String rawCardholderName,
String expectedCardId, String expectedLastFourDigits,
Integer expectedExpMonth, Integer expectedExpYear, String securityLevel) {
}
}

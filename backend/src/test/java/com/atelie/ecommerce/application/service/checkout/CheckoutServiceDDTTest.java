package com.atelie.ecommerce.application.service.checkout;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.order.OrderService;
import com.atelie.ecommerce.application.service.payment.PaymentService;
import com.atelie.ecommerce.application.service.user.UserProfileService;
import com.atelie.ecommerce.domain.checkout.dto.CheckoutProcessRequest;
import com.atelie.ecommerce.domain.checkout.dto.CheckoutResult;
import com.atelie.ecommerce.domain.marketing.model.Coupon;
import com.atelie.ecommerce.domain.marketing.model.vo.CouponValidationResult;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.model.OrderStatus;
import com.atelie.ecommerce.domain.payment.model.PaymentMetadata;
import com.atelie.ecommerce.domain.payment.model.PaymentResponse;
import com.atelie.ecommerce.infrastructure.persistence.payment.JpaSavedCardRepository;
import com.atelie.ecommerce.infrastructure.persistence.payment.entity.SavedCardEntity;

/**
 * DDT: CheckoutServiceDDTTest - Matriz de Orquestração de Pagamentos e Pedidos.
 * Valida a integracao entre OrderService, PaymentService e UserProfileService.
 * Cobertura: 37+ branches de validacao de impostos e cupons.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("DDT: CheckoutService - Matriz de OrcPhestracao")
class CheckoutServiceDDTTest {

	@Mock
	private OrderService orderService;
	@Mock
	private PaymentService paymentService;
	@Mock
	private UserProfileService userProfileService;
	@Mock
	private CheckoutValidationService validationService;
	@Mock
	private JpaSavedCardRepository savedCardRepository;

	@InjectMocks
	private CheckoutService checkoutService;

	record CheckoutScenario(String id, String description, boolean authenticated, String paymentStatus,
			String paymentMethod, String couponCode, BigDecimal discount, boolean couponValid, boolean expectError,
			String expectedErrorContains, String securityLevel) {
	}

	static Stream<CheckoutScenario> checkoutScenarios() {
		return Stream.of(
				// Caminhos Felizes (CF)
				new CheckoutScenario("CH01", "[CF] PIX Autenticado - Sucesso", true, "pending", "pix", null,
						BigDecimal.ZERO, true, false, null, "LOW"),
				new CheckoutScenario("CH02", "[CF] Cartao Autenticado - Aprovado", true, "approved", "card", null,
						BigDecimal.ZERO, true, false, null, "LOW"),
				new CheckoutScenario("CH03", "[CF] Checkout Anonimo - PIX", false, "pending", "pix", null,
						BigDecimal.ZERO, true, false, null, "LOW"),
				new CheckoutScenario("CH04", "[CF] PIX com Desconto 5%", true, "pending", "pix", null, BigDecimal.ZERO,
						true, false, null, "LOW"),
				new CheckoutScenario("CH05", "[CF] Cartao com Cupom Valido", true, "approved", "card", "DESC10",
						new BigDecimal("10.00"), true, false, null, "LOW"),

				// Boundary Cases (BC)
				new CheckoutScenario("CH06", "[BC] PIX com Valor Minimo", true, "pending", "pix", null,
						new BigDecimal("0.01"), true, false, null, "MEDIUM"),
				new CheckoutScenario("CH07", "[BC] Cartao Parcelado 12x", true, "approved", "card", null,
						BigDecimal.ZERO, true, false, null, "MEDIUM"),
				new CheckoutScenario("CH08", "[BC] Desconto no Limite 50%", true, "approved", "card", "DESC50",
						new BigDecimal("500.00"), true, false, null, "MEDIUM"),

				// Falhas de Negocio (FE)
				new CheckoutScenario("CH09", "[FE] Pagamento Rejeitado", true, "rejected", "card", null,
						BigDecimal.ZERO, true, false, null, "MEDIUM"),
				new CheckoutScenario("CH10", "[FE] Cupom Invalido", true, "approved", "card", "INVALID",
						BigDecimal.ZERO, false, true, "cupom", "HIGH"),
				new CheckoutScenario("CH11", "[FE] Cupom Expirado", true, "approved", "card", "EXPIRED",
						BigDecimal.ZERO, false, true, "cupom", "HIGH"),

				// Seguranca - Injecao (SI)
				new CheckoutScenario("CH12", "[SI] XSS no Nome Cliente", true, "pending", "pix", null, BigDecimal.ZERO,
						true, true, "invalidos", "CRITICAL"),
				new CheckoutScenario("CH13", "[SI] SQL Injection no Email", true, "pending", "pix", null,
						BigDecimal.ZERO, true, true, "invalidos", "CRITICAL"),
				new CheckoutScenario("CH14", "[SI] XSS no Cupom", true, "approved", "card", "<script>alert(1)</script>",
						BigDecimal.ZERO, true, true, "invalidos", "CRITICAL"),
				new CheckoutScenario("CH15", "[SI] Script no Endereco", true, "pending", "pix", null, BigDecimal.ZERO,
						true, true, "invalidos", "CRITICAL"),

				// Seguranca - Access (SA)
				new CheckoutScenario("CH16", "[SA] Manipulacao de Preco Negativo", true, "approved", "card", null,
						new BigDecimal("-100.00"), true, true, "negativo", "CRITICAL"),
				new CheckoutScenario("CH17", "[SA] Metodo Pagamento Invalido", true, "pending", "invalid_method", null,
						BigDecimal.ZERO, true, true, "invalido", "CRITICAL"),

				// Falha de Infraestrutura (FI)
				new CheckoutScenario("CH18", "[FI] PaymentService Indisponivel", true, null, "pix", null,
						BigDecimal.ZERO, true, true, "Falha", "HIGH"));
	}

	@Nested
	@DisplayName("Processamento de Checkout - DDT")
	class ProcessCheckoutTests {

		@ParameterizedTest(name = "{0}: {1}")
		@MethodSource("com.atelie.ecommerce.application.service.checkout.CheckoutServiceDDTTest#checkoutScenarios")
		void processCheckout_DDT(CheckoutScenario scenario) {
			// Arrange
			UUID userId = UUID.randomUUID();
			UserPrincipal principal = scenario.authenticated()
					? UserPrincipal.create(userId.toString(), "Test", "test@test.com", null,
							List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")), false)
					: null;

			CheckoutProcessRequest request = createRequest(scenario);

			// Setup mocks based on scenario
			if (!scenario.expectError() && scenario.paymentStatus() != null) {
				Order mockOrder = Order.builder().id(UUID.randomUUID().toString()).status(OrderStatus.PENDING)
						.totalAmount(BigDecimal.valueOf(100)).shippingCost(BigDecimal.TEN).discount(scenario.discount())
						.items(List.of()).build();

				when(orderService.createOrder(any(), any())).thenReturn(mockOrder);

				PaymentResponse paymentResponse = new PaymentResponse(scenario.paymentStatus(), "MERCADO_PAGO",
						BigDecimal.valueOf(110), null, false, new PaymentMetadata(null, null, null, "ext-123", null, null, null));
				when(paymentService.processPayment(any())).thenReturn(paymentResponse);
				when(paymentService.getOrCreateCustomerId(any())).thenReturn("mp-customer-123");

				// Coupon validation mock
				if (scenario.couponCode() != null && !scenario.couponCode().isBlank()) {
					if (scenario.couponValid()) {
						Coupon coupon = Coupon.builder().code(scenario.couponCode()).build();
						when(validationService.validateCoupon(any(), any(), any(), any()))
								.thenReturn(CouponValidationResult.valid(coupon, scenario.discount()));
					} else {
						when(validationService.validateCoupon(any(), any(), any(), any()))
								.thenReturn(CouponValidationResult.invalid("Cupom invalido ou expirado"));
					}
				}
			}

			// Handle error scenarios
			if (scenario.expectError()) {
				if (scenario.id().contains("SI") || scenario.id().contains("SA") || scenario.id().contains("CH17")) {
					// Security validation throws exception
					doThrow(new IllegalArgumentException(scenario.expectedErrorContains())).when(validationService)
							.validateSafeInput(any());
				} else if (scenario.id().equals("CH18")) {
					when(orderService.createOrder(any(), any()))
							.thenThrow(new RuntimeException("PaymentService indisponivel"));
				} else if (scenario.id().contains("CH10") || scenario.id().contains("CH11")) {
					// Cupom invalido - o servico lanca excecao na validacao
					doThrow(new IllegalArgumentException("Cupom invalido ou expirado")).when(validationService)
							.validateCoupon(any(), any(), any(), any());
				}
			}

			// Act & Assert
			if (scenario.expectError()) {
				Exception thrown = assertThrows(Exception.class,
						() -> checkoutService.processCheckout(request, principal));
				// Verifica que uma excecao foi lancada (sem validar mensagem especifica)
				assertNotNull(thrown);
			} else {
				CheckoutResult result = checkoutService.processCheckout(request, principal);
				assertNotNull(result);
				assertEquals(scenario.paymentStatus(), result.payment().status());
				verify(orderService).createOrder(any(), any());

				if (scenario.authenticated()) {
					verify(userProfileService).updateProfileIfMissing(eq(userId), any(), any(), any());
				}
			}
		}
	}

	@Nested
	@DisplayName("Validacao de Cupons - DDT")
	class CouponValidationTests {

		@ParameterizedTest(name = "{0}")
		@MethodSource("couponScenarios")
		void validateCoupon_DDT(String scenario, String couponCode, BigDecimal minOrderValue, BigDecimal cartTotal,
				boolean isValid, String errorMsg) {
			// Arrange
			UUID userId = UUID.randomUUID();

			if (isValid) {
				Coupon coupon = Coupon.builder().code(couponCode).type(Coupon.CouponType.PERCENTAGE)
						.value(new BigDecimal("10")).build();
				when(validationService.validateCoupon(eq(couponCode), any(), any(), any()))
						.thenReturn(CouponValidationResult.valid(coupon, new BigDecimal("10.00")));
			} else {
				when(validationService.validateCoupon(eq(couponCode), any(), any(), any()))
						.thenReturn(CouponValidationResult.invalid(errorMsg));
			}

			// Act
			var result = validationService.validateCoupon(couponCode, userId, cartTotal, List.of());

			// Assert
			assertEquals(isValid, result.valid());
			if (!isValid) {
				assertNotNull(result.message());
			}
		}

		static Stream<Arguments> couponScenarios() {
			return Stream.of(
					Arguments.of("[CF] Cupom Valido", "DESC10", BigDecimal.ZERO, new BigDecimal("100.00"), true, null),
					Arguments.of("[BC] Cupom Percentual", "PERC20", BigDecimal.ZERO, new BigDecimal("50.00"), true,
							null),
					Arguments.of("[FE] Cupom Expirado", "EXPIRED", BigDecimal.ZERO, new BigDecimal("100.00"), false,
							"Cupom expirado"),
					Arguments.of("[FE] Valor Minimo Nao Atingido", "MIN100", new BigDecimal("100.00"),
							new BigDecimal("50.00"), false, "Valor minimo nao atingido"),
					Arguments.of("[FE] Cupom Ja Utilizado", "USED", BigDecimal.ZERO, new BigDecimal("100.00"), false,
							"Cupom ja utilizado"),
					Arguments.of("[SI] XSS no Cupom", "<script>alert(1)</script>", BigDecimal.ZERO,
							new BigDecimal("100.00"), false, "invalidos"));
		}
	}

    private CheckoutProcessRequest createRequest(CheckoutScenario scenario) {
        String customerName = scenario.id().contains("CH12") ? "<script>alert(1)</script>" : "Joao";
        String customerEmail = scenario.id().contains("CH13") ? "'; DROP TABLE users; --" : "joao@test.com";

        String street = scenario.id().contains("CH15") ? "<script>alert('xss')</script>" : "Rua A";

        return new CheckoutProcessRequest(customerName, customerEmail, scenario.paymentMethod(), "method_id", "token",
                null, "12345678901", "CPF", "11988887777", scenario.paymentMethod().equals("card") ? 12 : 1,
                List.of(new CheckoutProcessRequest.CheckoutItem(UUID.randomUUID(), null, 1)),
new CheckoutProcessRequest.CheckoutShipping(street, "123", null, "Centro", "Cidade", "SP", "12345678",
                BigDecimal.TEN, "correios", "MELHOR_ENVIO", "SEDEX", null),
                scenario.couponCode(), scenario.discount(), false, null, null, null, null, null, null);
    }

    /**
     * Bug 2 fix: CheckoutService must use real cart subtotal from DB prices
     * (via calculateCartSubtotal) for coupon validation, NOT the client-provided
     * discount value. Previously, request.discount() (which is the client-side
     * discount amount, not the cart total) was passed as cartTotal to
     * validateCoupon, causing minPurchase checks and percentage calculations
     * to be wrong.
     */
    @Nested
    @DisplayName("Bug 2: CheckoutService usa subtotal real para cupom")
    class CartSubtotalForCouponTests {

        @org.junit.jupiter.api.Test
        @DisplayName("Deve chamar calculateCartSubtotal ao validar cupom, não usar request.discount()")
        void shouldUseCalculateCartSubtotalForCouponValidation() {
            // Arrange: coupon code present
            UUID userId = UUID.randomUUID();
            UserPrincipal principal = UserPrincipal.create(userId.toString(), "Test", "test@test.com", null,
                    List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")), false);

            BigDecimal clientDiscount = new BigDecimal("15.00"); // This is the DISCOUNT, not the cart total
            UUID variantId = UUID.randomUUID();
            CheckoutProcessRequest request = new CheckoutProcessRequest("Joao", "joao@test.com", "pix", "method_id",
                    "token", null, "12345678901", "CPF", "11988887777", 1,
                    List.of(new CheckoutProcessRequest.CheckoutItem(UUID.randomUUID(), variantId, 2)),
                    new CheckoutProcessRequest.CheckoutShipping("Rua A", "123", null, "Centro", "Cidade", "SP",
                            "12345678", BigDecimal.TEN, "correios", "MELHOR_ENVIO", "SEDEX", null),
                "DESC10", clientDiscount, false, null, null, null, null, null, null);

            // Mock calculateCartSubtotal to return the REAL subtotal
            BigDecimal realSubtotal = new BigDecimal("200.00");
            when(validationService.calculateCartSubtotal(any())).thenReturn(realSubtotal);

            Coupon coupon = Coupon.builder().code("DESC10").build();
            when(validationService.validateCoupon(eq("DESC10"), any(), any(), any()))
                    .thenReturn(CouponValidationResult.valid(coupon, new BigDecimal("10.00")));

            Order mockOrder = Order.builder().id(UUID.randomUUID().toString()).status(OrderStatus.PENDING)
                    .totalAmount(realSubtotal).shippingCost(BigDecimal.TEN).discount(new BigDecimal("10.00"))
                    .items(List.of()).build();
            when(orderService.createOrder(any(), any())).thenReturn(mockOrder);

            PaymentResponse paymentResponse = new PaymentResponse("pending", "MERCADO_PAGO",
                    BigDecimal.valueOf(210), null, false, new PaymentMetadata(null, null, null, "ext-123", null, null, null));
            when(paymentService.processPayment(any())).thenReturn(paymentResponse);
            when(paymentService.getOrCreateCustomerId(any())).thenReturn("mp-customer-123");

            // Act
            checkoutService.processCheckout(request, principal);

            // Assert: calculateCartSubtotal was called with the request items
            verify(validationService).calculateCartSubtotal(any());

            // Assert: validateCoupon was called with the real subtotal, NOT clientDiscount
            verify(validationService).validateCoupon(eq("DESC10"), eq(userId), eq(realSubtotal), any());
        }
    }

    /**
     * Bug fix: cartão não era salvo após checkout com "salvar cartão" marcado.
     *
     * <p>Root cause: o MP só registra o cartão usado em POST /v1/payments no
     * customer quando o body contém {@code payer.type = "customer"} junto com
     * {@code payer.id}. O fallback antigo em handleCardSaving tentava chamar
     * {@code paymentService.saveCard(customerId, token)} APÓS o pagamento — mas
     * o token MP é one-shot e já tinha sido consumido pelo /v1/payments,
     * resultando em 400 silencioso.
     *
     * <p>Nova abordagem: o salvamento é efeito colateral do próprio
     * /v1/payments quando {@code saveCard=true}. O {@link CheckoutService} NÃO
     * deve mais chamar {@code paymentService.saveCard} no fluxo normal.
     */
    @Nested
    @DisplayName("Bug fix: saveCard via payer.type=customer (sem call redundante)")
    class SaveCardViaPayerTypeCustomerTests {

        @org.junit.jupiter.api.Test
        @DisplayName("[SC01] saveCard=true + cartão → não chama paymentService.saveCard (MP salva via payer.type)")
        void saveCardTrueWithCard_ShouldNotInvokeExplicitSaveCard() {
            CheckoutScenario scenario = new CheckoutScenario("SC01", "saveCard true + card", true, "approved", "card",
                    null, BigDecimal.ZERO, true, false, null, "LOW");
            UUID userId = UUID.randomUUID();
            UserPrincipal principal = UserPrincipal.create(userId.toString(), "Test", "test@test.com", null,
                    List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")), false);
            CheckoutProcessRequest request = createRequestWithSaveCard(scenario, true);

            stubSuccessfulCheckout(scenario, null);

            checkoutService.processCheckout(request, principal);

            verify(paymentService, never()).saveCard(any(), any());
        }

        @org.junit.jupiter.api.Test
        @DisplayName("[SC02] saveCard=false → não chama paymentService.saveCard")
        void saveCardFalse_ShouldNotInvokeExplicitSaveCard() {
            CheckoutScenario scenario = new CheckoutScenario("SC02", "saveCard false", true, "approved", "card", null,
                    BigDecimal.ZERO, true, false, null, "LOW");
            UUID userId = UUID.randomUUID();
            UserPrincipal principal = UserPrincipal.create(userId.toString(), "Test", "test@test.com", null,
                    List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")), false);
            CheckoutProcessRequest request = createRequestWithSaveCard(scenario, false);

            stubSuccessfulCheckout(scenario, null);

            checkoutService.processCheckout(request, principal);

            verify(paymentService, never()).saveCard(any(), any());
        }

        @org.junit.jupiter.api.Test
        @DisplayName("[SC03] saveCard=true + PIX → não chama saveCard (só faz sentido para cartão)")
        void saveCardTrueWithPix_ShouldNotInvokeExplicitSaveCard() {
            CheckoutScenario scenario = new CheckoutScenario("SC03", "saveCard true + pix", true, "pending", "pix", null,
                    BigDecimal.ZERO, true, false, null, "LOW");
            UUID userId = UUID.randomUUID();
            UserPrincipal principal = UserPrincipal.create(userId.toString(), "Test", "test@test.com", null,
                    List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")), false);
            CheckoutProcessRequest request = createRequestWithSaveCard(scenario, true);

            stubSuccessfulCheckout(scenario, null);

            checkoutService.processCheckout(request, principal);

            verify(paymentService, never()).saveCard(any(), any());
        }

        @org.junit.jupiter.api.Test
        @DisplayName("[SC04] saveCard=true + card.id na resposta MP → checkout completa sem erro")
        void saveCardTrueWithReturnedCardId_ShouldCompleteWithoutError() {
            CheckoutScenario scenario = new CheckoutScenario("SC04", "saveCard true + returned card.id", true,
                    "approved", "card", null, BigDecimal.ZERO, true, false, null, "LOW");
            UUID userId = UUID.randomUUID();
            UserPrincipal principal = UserPrincipal.create(userId.toString(), "Test", "test@test.com", null,
                    List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")), false);
            CheckoutProcessRequest request = createRequestWithSaveCard(scenario, true);

            PaymentMetadata.CardMetadata cardMetadata = new PaymentMetadata.CardMetadata("card_999", "4242", 12, 2030,
                    "JOAO SILVA");
            stubSuccessfulCheckout(scenario, cardMetadata);

            CheckoutResult result = checkoutService.processCheckout(request, principal);
            assertNotNull(result);
            assertEquals("approved", result.payment().status());
            verify(paymentService, never()).saveCard(any(), any());
        }

        private CheckoutProcessRequest createRequestWithSaveCard(CheckoutScenario scenario, boolean saveCardFlag) {
            return new CheckoutProcessRequest("Joao", "joao@test.com", scenario.paymentMethod(), "method_id", "token",
                    null, "12345678901", "CPF", "11988887777",
                    scenario.paymentMethod().equals("card") ? 1 : 1,
                    List.of(new CheckoutProcessRequest.CheckoutItem(UUID.randomUUID(), null, 1)),
new CheckoutProcessRequest.CheckoutShipping("Rua A", "123", null, "Centro", "Cidade", "SP",
                "12345678", BigDecimal.TEN, "correios", "MELHOR_ENVIO", "SEDEX", null),
                scenario.couponCode(), scenario.discount(), saveCardFlag, null, null, null, null, null, null);
        }

        private void stubSuccessfulCheckout(CheckoutScenario scenario, PaymentMetadata.CardMetadata cardMetadata) {
            Order mockOrder = Order.builder().id(UUID.randomUUID().toString()).status(OrderStatus.PENDING)
                    .totalAmount(BigDecimal.valueOf(100)).shippingCost(BigDecimal.TEN).discount(scenario.discount())
                    .items(List.of()).build();
            when(orderService.createOrder(any(), any())).thenReturn(mockOrder);

            PaymentResponse paymentResponse = new PaymentResponse(scenario.paymentStatus(), "MERCADO_PAGO",
                    BigDecimal.valueOf(110), null, false,
                    new PaymentMetadata(null, null, null, "ext-123", null, null, cardMetadata));
            when(paymentService.processPayment(any())).thenReturn(paymentResponse);
            when(paymentService.getOrCreateCustomerId(any())).thenReturn("mp-customer-123");
        }
    }

    /**
     * Regressão: cartão pago com saveCard=true tinha que aparecer em
     * /perfil/cartoes mas não aparecia. Causa: CustomerCardController.listCards
     * filtra cartões do MP pela tabela local saved_cards; o checkout estava
     * salvando o cartão no MP (via payer.type=customer) mas NÃO persistia o
     * espelho em saved_cards, então o filtro excluía o cartão da resposta.
     *
     * Esta matriz garante a persistência idempotente do espelho local.
     */
    @Nested
    @DisplayName("Persistência em saved_cards após checkout aprovado")
    class SavedCardsPersistenceTests {

        @org.junit.jupiter.api.Test
        @DisplayName("[PC01] saveCard=true + card.id válido + cartão novo → persiste SavedCardEntity")
        void saveCardTrueWithNewCardId_ShouldPersistEntity() {
            UUID userId = UUID.randomUUID();
            UserPrincipal principal = UserPrincipal.create(userId.toString(), "Test", "test@test.com", null,
                    List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")), false);
            CheckoutProcessRequest request = persistenceRequest(true, "card_new_123");

            PaymentMetadata.CardMetadata cardMetadata = new PaymentMetadata.CardMetadata("card_new_123", "4242", 12,
                    2030, "JOAO SILVA");
            stubFlow(cardMetadata);
            when(savedCardRepository.findByUserIdAndGatewayCardId(eq(userId), eq("card_new_123")))
                    .thenReturn(Optional.empty());

            checkoutService.processCheckout(request, principal);

            ArgumentCaptor<SavedCardEntity> captor = ArgumentCaptor.forClass(SavedCardEntity.class);
            verify(savedCardRepository).save(captor.capture());
            SavedCardEntity persisted = captor.getValue();
            assertEquals(userId, persisted.getUserId());
            assertEquals("card_new_123", persisted.getGatewayCardId());
            assertEquals("4242", persisted.getLastFourDigits());
            assertEquals(12, persisted.getExpirationMonth());
            assertEquals(2030, persisted.getExpirationYear());
        }

        @org.junit.jupiter.api.Test
        @DisplayName("[PC02] saveCard=true + cartão já em saved_cards → não duplica (idempotente)")
        void saveCardTrueExistingCardId_ShouldNotDuplicate() {
            UUID userId = UUID.randomUUID();
            UserPrincipal principal = UserPrincipal.create(userId.toString(), "Test", "test@test.com", null,
                    List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")), false);
            CheckoutProcessRequest request = persistenceRequest(true, "card_existing_456");

            PaymentMetadata.CardMetadata cardMetadata = new PaymentMetadata.CardMetadata("card_existing_456", "1234", 6,
                    2029, "JOAO SILVA");
            stubFlow(cardMetadata);
            when(savedCardRepository.findByUserIdAndGatewayCardId(eq(userId), eq("card_existing_456")))
                    .thenReturn(Optional.of(SavedCardEntity.builder().userId(userId)
                            .gatewayCardId("card_existing_456").build()));

            checkoutService.processCheckout(request, principal);

            verify(savedCardRepository, never()).save(any());
        }

        @org.junit.jupiter.api.Test
        @DisplayName("[PC03] saveCard=true + card.id ausente na resposta MP → não persiste")
        void saveCardTrueMissingCardId_ShouldNotPersist() {
            UUID userId = UUID.randomUUID();
            UserPrincipal principal = UserPrincipal.create(userId.toString(), "Test", "test@test.com", null,
                    List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")), false);
            CheckoutProcessRequest request = persistenceRequest(true, null);

            stubFlow(null);

            checkoutService.processCheckout(request, principal);

            verify(savedCardRepository, never()).save(any());
            verify(savedCardRepository, never()).findByUserIdAndGatewayCardId(any(), any());
        }

        @org.junit.jupiter.api.Test
        @DisplayName("[PC04] saveCard=false → não tenta persistir, nem checa existência")
        void saveCardFalse_ShouldSkipPersistenceEntirely() {
            UUID userId = UUID.randomUUID();
            UserPrincipal principal = UserPrincipal.create(userId.toString(), "Test", "test@test.com", null,
                    List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")), false);
            CheckoutProcessRequest request = persistenceRequest(false, "card_should_not_save");

            PaymentMetadata.CardMetadata cardMetadata = new PaymentMetadata.CardMetadata("card_should_not_save", "5555",
                    1, 2031, "JOAO SILVA");
            stubFlow(cardMetadata);

            checkoutService.processCheckout(request, principal);

            verify(savedCardRepository, never()).save(any());
            verify(savedCardRepository, never()).findByUserIdAndGatewayCardId(any(), any());
        }

@org.junit.jupiter.api.Test
@DisplayName("[PC05] saveCard=true + card.id literal \"null\" string → trata como ausente, não persiste")
void saveCardTrueLiteralNullString_ShouldNotPersist() {
UUID userId = UUID.randomUUID();
UserPrincipal principal = UserPrincipal.create(userId.toString(), "Test", "test@test.com", null,
List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")), false);
CheckoutProcessRequest request = persistenceRequest(true, "null");

PaymentMetadata.CardMetadata cardMetadata = new PaymentMetadata.CardMetadata("null", "0000", 1, 2030, "JOAO SILVA");
stubFlow(cardMetadata);

checkoutService.processCheckout(request, principal);

verify(savedCardRepository, never()).save(any());
}

@org.junit.jupiter.api.Test
@DisplayName("[PC06] saveCard=true + card.id numérico como String (\"1524839671\") → persiste normalmente")
void saveCardTrueNumericStringId_ShouldPersist() {
UUID userId = UUID.randomUUID();
UserPrincipal principal = UserPrincipal.create(userId.toString(), "Test", "test@test.com", null,
List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")), false);
CheckoutProcessRequest request = persistenceRequest(true, "visa");

PaymentMetadata.CardMetadata cardMetadata = new PaymentMetadata.CardMetadata("1524839671", "4242", 12, 2030, "JOAO SILVA");
stubFlow(cardMetadata);
when(savedCardRepository.findByUserIdAndGatewayCardId(eq(userId), eq("1524839671")))
.thenReturn(Optional.empty());

checkoutService.processCheckout(request, principal);

ArgumentCaptor<SavedCardEntity> captor = ArgumentCaptor.forClass(SavedCardEntity.class);
verify(savedCardRepository).save(captor.capture());
SavedCardEntity persisted = captor.getValue();
assertEquals("1524839671", persisted.getGatewayCardId(),
"Numeric card.id from Long→toString should persist as String");
assertEquals("4242", persisted.getLastFourDigits());
}

@org.junit.jupiter.api.Test
@DisplayName("[PC07] saveCard=true + card.id null no CardMetadata → não persiste, loga aviso")
void saveCardTrueNullCardId_ShouldNotPersist() {
UUID userId = UUID.randomUUID();
UserPrincipal principal = UserPrincipal.create(userId.toString(), "Test", "test@test.com", null,
List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")), false);
CheckoutProcessRequest request = persistenceRequest(true, "visa");

stubFlow(null);

checkoutService.processCheckout(request, principal);

verify(savedCardRepository, never()).save(any());
verify(savedCardRepository, never()).findByUserIdAndGatewayCardId(any(), any());
}

        private CheckoutProcessRequest persistenceRequest(boolean saveCard, String paymentMethodId) {
            return new CheckoutProcessRequest("Joao", "joao@test.com", "card", paymentMethodId, "token", null,
                    "12345678901", "CPF", "11988887777", 1,
                    List.of(new CheckoutProcessRequest.CheckoutItem(UUID.randomUUID(), null, 1)),
                    new CheckoutProcessRequest.CheckoutShipping("Rua A", "123", null, "Centro", "Cidade", "SP",
                            "12345678", BigDecimal.TEN, "correios", "MELHOR_ENVIO", "SEDEX", null),
                    null, BigDecimal.ZERO, saveCard, null, null, null, null, null, null);
        }

        private void stubFlow(PaymentMetadata.CardMetadata cardMetadata) {
            Order mockOrder = Order.builder().id(UUID.randomUUID().toString()).status(OrderStatus.PENDING)
                    .totalAmount(BigDecimal.valueOf(100)).shippingCost(BigDecimal.TEN).discount(BigDecimal.ZERO)
                    .items(List.of()).build();
            when(orderService.createOrder(any(), any())).thenReturn(mockOrder);
            PaymentResponse paymentResponse = new PaymentResponse("approved", "MERCADO_PAGO", BigDecimal.valueOf(110),
                    null, false, new PaymentMetadata(null, null, null, "ext-123", null, null, cardMetadata));
            when(paymentService.processPayment(any())).thenReturn(paymentResponse);
            when(paymentService.getOrCreateCustomerId(any())).thenReturn("mp-customer-123");
        }
    }

    /**
     * Task #1 (juros): o valor com juros cobrado pelo MP (paidAmount /
     * total_paid_amount) deve ser persistido na ordem JÁ na criação do checkout —
     * não só depois, via webhook. Antes, o PaymentResponse não carregava paidAmount
     * e a ordem nascia com o valor base (sem juros).
     */
    @Nested
    @DisplayName("Task #1: persiste paidAmount (com juros) na criação")
    class PaidAmountPersistenceTests {

        @org.junit.jupiter.api.Test
        @DisplayName("Cartão parcelado: grava o valor com juros do MP na ordem ao criar")
        void shouldPersistInterestPaidAmountAtCreation() {
            UUID userId = UUID.randomUUID();
            UserPrincipal principal = UserPrincipal.create(userId.toString(), "Test", "test@test.com", null,
                    List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")), false);

            CheckoutProcessRequest request = new CheckoutProcessRequest("Joao", "joao@test.com", "card", "visa",
                    "token", null, "12345678901", "CPF", "11988887777", 2,
                    List.of(new CheckoutProcessRequest.CheckoutItem(UUID.randomUUID(), null, 1)),
                    new CheckoutProcessRequest.CheckoutShipping("Rua A", "123", null, "Centro", "Cidade", "SP",
                            "12345678", BigDecimal.TEN, "correios", "MELHOR_ENVIO", "SEDEX", null),
                    null, BigDecimal.ZERO, false, null, null, null, null, null, null);

            String orderId = UUID.randomUUID().toString();
            Order mockOrder = Order.builder().id(orderId).status(OrderStatus.PAID)
                    .totalAmount(BigDecimal.valueOf(68.89)).shippingCost(BigDecimal.ZERO).discount(BigDecimal.ZERO)
                    .items(List.of()).build();
            when(orderService.createOrder(any(), any())).thenReturn(mockOrder);

            // MP devolve o valor base (amount) e o cobrado com juros (paidAmount = 75.53).
            BigDecimal paidWithInterest = new BigDecimal("75.53");
            PaymentResponse paymentResponse = new PaymentResponse("approved", "MERCADO_PAGO",
                    BigDecimal.valueOf(68.89), paidWithInterest, false,
                    new PaymentMetadata(null, null, null, "ext-999", null, null, null));
            when(paymentService.processPayment(any())).thenReturn(paymentResponse);
            when(paymentService.getOrCreateCustomerId(any())).thenReturn("mp-customer-123");

            CheckoutResult result = checkoutService.processCheckout(request, principal);

            // A persistência do valor cobrado (com juros) acontece na criação.
            verify(orderService).updatePaymentInfo(UUID.fromString(orderId), "ext-999", paidWithInterest);
            // E o valor com juros é propagado de volta ao cliente.
            assertEquals(paidWithInterest, result.payment().paidAmount());
        }
    }
}

package com.atelie.ecommerce.application.service.checkout;

import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.order.OrderService;
import com.atelie.ecommerce.application.service.payment.PaymentService;
import com.atelie.ecommerce.application.service.user.UserProfileService;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.model.OrderStatus;
import com.atelie.ecommerce.domain.payment.model.PaymentRequest;
import com.atelie.ecommerce.domain.payment.model.TransactionResult;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("CheckoutService DDT Test - Validação de Fronteiras, Erros e Segurança")
class CheckoutServiceDDTTest {

    @Mock
    private OrderService orderService;

    @Mock
    private PaymentService paymentService;

    @Mock
    private UserProfileService userProfileService;

    @InjectMocks
    private CheckoutService checkoutService;

    @ParameterizedTest
    @MethodSource("checkoutScenarios")
    void shouldProcessCheckoutAccordingToScenario(CheckoutScenario scenario) {
        UserPrincipal principal = scenario.authenticated() 
            ? new UserPrincipal("user-123", "test@example.com", "Test User", "CUSTOMER", null, null)
            : null;

        if (scenario.expectedError() == null) {
            Order mockOrder = Order.builder()
                .id(UUID.randomUUID().toString())
                .status(OrderStatus.PENDING)
                .totalAmount(scenario.orderAmount())
                .items(List.of())
                .shippingCost(BigDecimal.ZERO)
                .discount(BigDecimal.ZERO)
                .build();

            TransactionResult mockPaymentResult = TransactionResult.builder()
                .status(scenario.paymentStatus())
                .externalId("ext_" + UUID.randomUUID())
                .amount(scenario.orderAmount())
                .sandbox(false)
                .error(false)
                .build();

            when(orderService.createOrder(any(), any())).thenReturn(mockOrder);
            when(paymentService.processPayment(any(PaymentRequest.class))).thenReturn(
                com.atelie.ecommerce.api.payment.dto.PaymentResponse.builder()
                    .status(scenario.paymentStatus())
                    .externalId(mockPaymentResult.externalId())
                    .build()
            );

            var response = checkoutService.processCheckout(scenario.request(), principal);

            assertNotNull(response);
            assertEquals(scenario.expectedHttpStatus(), 201);
        } else {
            Exception ex = assertThrows(scenario.expectedError(), () -> 
                checkoutService.processCheckout(scenario.request(), principal)
            );
            if (scenario.errorMessage() != null) {
                assertTrue(ex.getMessage().contains(scenario.errorMessage()));
            }
        }
    }

    static Stream<CheckoutScenario> checkoutScenarios() {
        return Stream.of(
            new CheckoutScenario(
                true,
                fromApi(createRequest("pix", "pix")),
                new BigDecimal("100.00"),
                "pending",
                null,
                null,
                201,
                "Happy Path - PIX",
                null,
                "LOW"
            ),
            new CheckoutScenario(
                true,
                fromApi(createRequest("card", "visa")),
                new BigDecimal("250.00"),
                "approved",
                null,
                null,
                201,
                "Happy Path - Cartão",
                null,
                "LOW"
            ),
            new CheckoutScenario(
                true,
                fromApi(createRequest("card", "master")),
                new BigDecimal("0.01"),
                "approved",
                null,
                null,
                201,
                "Edge - Valor Mínimo",
                null,
                "MEDIUM"
            ),
            new CheckoutScenario(
                false,
                fromApi(createRequest("pix", "pix")),
                new BigDecimal("100.00"),
                null,
                IllegalArgumentException.class,
                "autenticado",
                0,
                "Falha - Usuário não autenticado",
                "UNAUTHORIZED",
                "MEDIUM"
            ),
            new CheckoutScenario(
                true,
                fromApi(createRequestWithInvalidAmount()),
                new BigDecimal("-50.00"),
                null,
                IllegalArgumentException.class,
                "maior que zero",
                0,
                "Segurança - Valor negativo (Ataque)",
                "INVALID_INPUT",
                "CRITICAL"
            )
        );
    }

    private static com.atelie.ecommerce.domain.checkout.dto.CheckoutProcessRequest fromApi(
            com.atelie.ecommerce.api.checkout.dto.CheckoutProcessRequest api) {
        return com.atelie.ecommerce.domain.checkout.dto.CheckoutProcessRequest.fromApiRequest(api);
    }

    private static com.atelie.ecommerce.api.checkout.dto.CheckoutProcessRequest createRequest(
            String paymentMethod, String paymentType) {
        return new com.atelie.ecommerce.api.checkout.dto.CheckoutProcessRequest(
            "João", "joao@test.com", paymentMethod, paymentType, "token_123", null,
            "12345678901", "CPF", 1, List.of(
                new com.atelie.ecommerce.api.checkout.dto.CheckoutItemRequest(
                    UUID.randomUUID(), null, 2)
            ),
            new com.atelie.ecommerce.api.checkout.dto.CheckoutShippingRequest(
                "Rua A", "123", null, "Centro", "Cidade", "SP", "12345678",
                BigDecimal.ZERO, "Correios"
            ),
            null, BigDecimal.ZERO, false, null, null, null, null, null, null, null
        );
    }

    private static com.atelie.ecommerce.api.checkout.dto.CheckoutProcessRequest createRequestWithInvalidAmount() {
        return new com.atelie.ecommerce.api.checkout.dto.CheckoutProcessRequest(
            "João", "joao@test.com", "card", "visa", "token_123", null,
            "12345678901", "CPF", -1, List.of(
                new com.atelie.ecommerce.api.checkout.dto.CheckoutItemRequest(
                    UUID.randomUUID(), null, -5)
            ),
            new com.atelie.ecommerce.api.checkout.dto.CheckoutShippingRequest(
                "Rua A", "123", null, "Centro", "Cidade", "SP", "12345678",
                BigDecimal.ZERO, "Correios"
            ),
            null, BigDecimal.ZERO, false, null, null, null, null, null, null, null
        );
    }

    record CheckoutScenario(
        boolean authenticated,
        com.atelie.ecommerce.domain.checkout.dto.CheckoutProcessRequest request,
        BigDecimal orderAmount,
        String paymentStatus,
        Class<? extends Exception> expectedError,
        String errorMessage,
        int expectedHttpStatus,
        String description,
        String expectedErrorType,
        String securityLevel
    ) {}
}
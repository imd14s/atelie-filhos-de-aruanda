package com.atelie.ecommerce.application.service.payment;

import com.atelie.ecommerce.domain.payment.model.PaymentResponse;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.repository.OrderRepository;
import com.atelie.ecommerce.domain.payment.model.PaymentRequest;
import com.atelie.ecommerce.domain.payment.model.TransactionResult;
import com.atelie.ecommerce.domain.payment.port.PaymentGatewayPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private PaymentGatewayPort gatewayPort;

    @Mock
    private OrderRepository orderRepository;

    @InjectMocks
    private PaymentService paymentService;

    private UUID orderId;
    private String customerName;
    private String customerEmail;
    private BigDecimal amount;

    @BeforeEach
    void setUp() {
        orderId = UUID.randomUUID();
        customerName = "Maria Silva";
        customerEmail = "maria@test.com";
        amount = new BigDecimal("150.00");
    }

    @ParameterizedTest
    @MethodSource("providePaymentScenarios")
    @DisplayName("🛡️ DDT: Validação de Processamento de Pagamento (Fronteiras, Erros e Segurança)")
    void shouldProcessPaymentAccordingToScenario(PaymentScenario scenario) {
        // Arrange
        Order order = Order.builder()
                .id(orderId.toString())
                .customerName(customerName)
                .customerEmail(customerEmail)
                .totalAmount(scenario.amount())
                .build();

        if (scenario.orderFound()) {
            when(orderRepository.findById(orderId.toString())).thenReturn(Optional.of(order));
        } else {
            when(orderRepository.findById(orderId.toString())).thenReturn(Optional.empty());
        }

        if (scenario.expectedError() == null) {
            Map<String, Object> mockRaw = new java.util.HashMap<>();
            mockRaw.put("qr_code", "pix-123");
            mockRaw.put("status_detail", "accredited");

            TransactionResult result = TransactionResult.builder()
                    .status(scenario.gatewayStatus())
                    .externalId("ext_123")
                    .amount(scenario.amount())
                    .sandbox(scenario.isSandbox())
                    .rawPayload(mockRaw)
                    .error(false)
                    .build();
            when(gatewayPort.processPayment(any(PaymentRequest.class))).thenReturn(result);
        }

        // Act & Assert
        if (scenario.expectedError() != null) {
            Exception ex = assertThrows(scenario.expectedError(), () -> 
                paymentService.createPixPayment(orderId, customerName, customerEmail, scenario.amount(), null, null)
            );
            if (scenario.errorMessage() != null) {
                assertTrue(ex.getMessage().contains(scenario.errorMessage()));
            }
        } else {
            PaymentResponse response = paymentService.createPixPayment(orderId, customerName, customerEmail, scenario.amount(), null, null);
            assertNotNull(response);
            assertEquals(scenario.expectedStatus(), response.status());
            assertEquals(scenario.isSandbox(), response.sandbox());
        }
    }

    static java.util.stream.Stream<PaymentScenario> providePaymentScenarios() {
        return java.util.stream.Stream.of(
            // [Caminho Feliz]
            new PaymentScenario("approved", new BigDecimal("150.00"), true, "approved", false, true, null, null, "Sucesso - Aprovado", null, "LOW"),
            new PaymentScenario("pending", new BigDecimal("150.00"), true, "pending", false, true, null, null, "Sucesso - Pendente", null, "LOW"),
            
            // [Edge Cases / Fronteiras]
            new PaymentScenario("approved", new BigDecimal("0.01"), true, "approved", false, true, null, null, "Valor Mínimo", null, "MEDIUM"),
            
            // [Falhas de Domínio]
            new PaymentScenario(null, new BigDecimal("150.00"), false, null, false, false, com.atelie.ecommerce.domain.exception.NotFoundException.class, "não encontrado", "Pedido não encontrado", "NOT_FOUND", "MEDIUM"),
            
            // [Segurança / Integridade]
            new PaymentScenario(null, new BigDecimal("-10.00"), true, null, false, true, com.atelie.ecommerce.domain.exception.BusinessException.class, "maior que zero", "Valor negativo (Ataque)", "INVALID_INPUT", "CRITICAL")
        );
    }

    record PaymentScenario(
        String gatewayStatus,
        BigDecimal amount,
        boolean orderFound,
        String expectedStatus,
        boolean isSandbox,
        boolean gatewayCalled,
        Class<? extends Exception> expectedError,
        String errorMessage,
        String description,
        String expectedErrorType,
        String securityLevel
    ) {}

    @Test
    @DisplayName("Deve detectar modo Sandbox via resultado do Gateway")
    void shouldDetectSandboxModeViaResult() {
        Map<String, Object> payload = new HashMap<>();
        payload.put("status", "approved");
        payload.put("mp_public_key_used", "TEST-12345");

        TransactionResult result = TransactionResult.builder()
                 .status("approved")
                 .externalId("ext_test")
                 .sandbox(true)
                 .rawPayload(payload)
                 .error(false)
                 .build();

        when(gatewayPort.processPayment(any())).thenReturn(result);

        Order order = Order.builder()
                .id(orderId.toString())
                .customerName(customerName)
                .customerEmail(customerEmail)
                .items(new java.util.ArrayList<>())
                .totalAmount(amount)
                .discount(BigDecimal.ZERO)
                .shippingCost(BigDecimal.ZERO)
                .build();
        when(orderRepository.findById(orderId.toString())).thenReturn(Optional.of(order));

        PaymentRequest paymentRequest = PaymentRequest.builder()
                .orderId(orderId)
                .amount(amount)
                .customerName(customerName)
                .customerEmail(customerEmail)
                .paymentMethod("card")
                .paymentMethodId("visa")
                .token("token_123")
                .installments(1)
                .build();

        PaymentResponse response = paymentService.processPayment(paymentRequest);

        assertTrue(response.sandbox());
    }

    @Test
    @DisplayName("Deve lançar exceção quando o GatewayPort reportar erro")
    void shouldThrowExceptionWhenGatewayFails() {
        TransactionResult result = TransactionResult.builder()
                .error(true)
                .errorMessage("Cartão recusado")
                .build();

        when(gatewayPort.processPayment(any())).thenReturn(result);

        Order order = Order.builder()
                .id(orderId.toString())
                .customerName(customerName)
                .customerEmail(customerEmail)
                .items(new java.util.ArrayList<>())
                .totalAmount(amount)
                .discount(BigDecimal.ZERO)
                .shippingCost(BigDecimal.ZERO)
                .build();
        when(orderRepository.findById(orderId.toString())).thenReturn(Optional.of(order));

        PaymentRequest paymentRequest = PaymentRequest.builder()
                .orderId(orderId)
                .amount(amount)
                .customerName(customerName)
                .customerEmail(customerEmail)
                .paymentMethod("card")
                .paymentMethodId("master")
                .token("invalid")
                .installments(1)
                .build();

        RuntimeException exception = assertThrows(RuntimeException.class, () -> 
            paymentService.processPayment(paymentRequest)
        );

        assertTrue(exception.getMessage().contains("Cartão recusado"));
    }

    @Test
    @DisplayName("Deve processar reembolso com sucesso via GatewayPort")
    void shouldProcessRefundSuccessfully() {
        TransactionResult result = TransactionResult.builder()
                .status("refunded")
                .error(false)
                .build();

        when(gatewayPort.refund(eq("pay_123"), any())).thenReturn(result);

        TransactionResult response = paymentService.refundPayment("pay_123", amount);

        assertFalse(response.isError());
        assertEquals("refunded", response.getStatus());
    }

    @Test
    @DisplayName("Deve tokenizar cartão salvo automaticamente via GatewayPort")
    void shouldTokenizeSavedCardWhenCardIdIsProvided() {
        String cardId = "card_999";
        String customerId = "cust_123";
        String generatedToken = "token_generated";

        TransactionResult result = TransactionResult.builder()
                .status("approved")
                .error(false)
                .rawPayload(new HashMap<>())
                .build();

        when(gatewayPort.createCardToken(eq(customerId), eq(cardId), any())).thenReturn(generatedToken);
        when(gatewayPort.processPayment(any())).thenReturn(result);

        Order order = Order.builder()
                .id(orderId.toString())
                .customerName(customerName)
                .customerEmail(customerEmail)
                .items(new java.util.ArrayList<>())
                .totalAmount(amount)
                .discount(BigDecimal.ZERO)
                .shippingCost(BigDecimal.ZERO)
                .build();
        when(orderRepository.findById(orderId.toString())).thenReturn(Optional.of(order));

        PaymentRequest paymentRequest = PaymentRequest.builder()
                .orderId(orderId)
                .amount(amount)
                .customerName(customerName)
                .customerEmail(customerEmail)
                .paymentMethod("card")
                .paymentMethodId("visa")
                .cardId(cardId)
                .customerId(customerId)
                .installments(1)
                .build();

        paymentService.processPayment(paymentRequest);

        // Verifica se o GatewayPort recebeu o token correto
        org.mockito.ArgumentCaptor<PaymentRequest> captor = org.mockito.ArgumentCaptor.forClass(PaymentRequest.class);
        org.mockito.Mockito.verify(gatewayPort).processPayment(captor.capture());
        
        assertEquals(generatedToken, captor.getValue().getToken());
    }
}

package com.atelie.ecommerce.application.service.payment;

import com.atelie.ecommerce.api.payment.dto.PaymentResponse;
import com.atelie.ecommerce.api.serviceengine.ServiceOrchestrator;
import com.atelie.ecommerce.api.serviceengine.ServiceResult;
import com.atelie.ecommerce.domain.service.model.ServiceType;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.repository.OrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private ServiceOrchestrator orchestrator;

    @Mock
    private com.atelie.ecommerce.domain.payment.port.PaymentGatewayPort gatewayPort;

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

    @Test
    @DisplayName("Deve processar pagamento PIX com sucesso")
    void shouldProcessPixPaymentSuccessfully() {
        Map<String, Object> payload = new HashMap<>();
        payload.put("status", "pending");
        payload.put("qr_code", "000201...");
        payload.put("mp_public_key_used", "APP_USR-123");

        ServiceResult result = new ServiceResult(true, "MERCADOPAGO", payload, null);

        when(orchestrator.execute(eq(ServiceType.PAYMENT), anyMap(), eq("PRODUCTION")))
                .thenReturn(result);
        
        Order order = Order.builder()
                .id(orderId.toString())
                .customerName(customerName)
                .customerEmail(customerEmail)
                .items(new java.util.ArrayList<>())
                .totalAmount(amount)
                .discount(BigDecimal.ZERO)
                .shippingCost(BigDecimal.ZERO)
                .build();
        when(orderRepository.findById(orderId.toString())).thenReturn(java.util.Optional.of(order));

        PaymentResponse response = paymentService.createPixPayment(orderId, customerName, customerEmail, amount, null, null);

        assertNotNull(response);
        assertEquals("pending", response.status());
        assertEquals("MERCADOPAGO", response.provider());
        assertFalse(response.sandbox());
        assertEquals(amount, response.amount());
    }

    @Test
    @DisplayName("Deve detectar modo Sandbox via chave pública")
    void shouldDetectSandboxModeViaKey() {
        Map<String, Object> payload = new HashMap<>();
        payload.put("status", "approved");
        payload.put("mp_public_key_used", "TEST-12345");

        ServiceResult result = new ServiceResult(true, "MERCADOPAGO", payload, null);

        when(orchestrator.execute(any(), anyMap(), anyString())).thenReturn(result);

        Order order = Order.builder()
                .id(orderId.toString())
                .customerName(customerName)
                .customerEmail(customerEmail)
                .items(new java.util.ArrayList<>())
                .totalAmount(amount)
                .discount(BigDecimal.ZERO)
                .shippingCost(BigDecimal.ZERO)
                .build();
        when(orderRepository.findById(orderId.toString())).thenReturn(java.util.Optional.of(order));

        PaymentResponse response = paymentService.processPayment(orderId, customerName, customerEmail, amount, "card", "visa", "token_123", null, 1, null, null, null, null, null, null, null, null, null);

        assertTrue(response.sandbox());
    }

    @Test
    @DisplayName("Deve lançar exceção quando o orquestrador falhar")
    void shouldThrowExceptionWhenOrchestratorFails() {
        Map<String, Object> payload = new HashMap<>();
        payload.put("message", "Cartão recusado");
        ServiceResult result = new ServiceResult(false, "MERCADOPAGO", payload, "REJECTED");

        when(orchestrator.execute(any(), anyMap(), anyString())).thenReturn(result);

        Order order = Order.builder()
                .id(orderId.toString())
                .customerName(customerName)
                .customerEmail(customerEmail)
                .items(new java.util.ArrayList<>())
                .totalAmount(amount)
                .discount(BigDecimal.ZERO)
                .shippingCost(BigDecimal.ZERO)
                .build();
        when(orderRepository.findById(orderId.toString())).thenReturn(java.util.Optional.of(order));

        RuntimeException exception = assertThrows(RuntimeException.class, () -> 
            paymentService.processPayment(orderId, customerName, customerEmail, amount, "card", "master", "invalid", null, 1, null, null, null, null, null, null, null, null, null)
        );

        assertTrue(exception.getMessage().contains("Cartão recusado"));
    }

    @Test
    @DisplayName("Deve processar reembolso com sucesso")
    void shouldProcessRefundSuccessfully() {
        Map<String, Object> payload = new HashMap<>();
        payload.put("status", "refunded");
        ServiceResult result = new ServiceResult(true, "MERCADOPAGO", payload, null);

        when(orchestrator.execute(eq(ServiceType.PAYMENT), anyMap(), eq("PRODUCTION"))).thenReturn(result);

        ServiceResult response = paymentService.refundPayment("pay_123", amount);

        assertTrue(response.success());
        assertEquals("refunded", response.payload().get("status"));
    }

    @Test
    @DisplayName("Deve tokenizar cartão salvo automaticamente quando cardId é enviado")
    void shouldTokenizeSavedCardWhenCardIdIsProvided() {
        String cardId = "card_999";
        String customerId = "cust_123";
        String generatedToken = "token_generated_by_client";

        Map<String, Object> payload = new HashMap<>();
        payload.put("status", "approved");
        payload.put("mp_public_key_used", "APP_USR-123");
        ServiceResult result = new ServiceResult(true, "MERCADOPAGO", payload, null);

        when(gatewayPort.createCardToken(eq(customerId), eq(cardId), any())).thenReturn(generatedToken);
        when(orchestrator.execute(eq(ServiceType.PAYMENT), anyMap(), eq("PRODUCTION"))).thenReturn(result);

        Order order = Order.builder()
                .id(orderId.toString())
                .customerName(customerName)
                .customerEmail(customerEmail)
                .items(new java.util.ArrayList<>())
                .totalAmount(amount)
                .discount(BigDecimal.ZERO)
                .shippingCost(BigDecimal.ZERO)
                .build();
        when(orderRepository.findById(orderId.toString())).thenReturn(java.util.Optional.of(order));

        paymentService.processPayment(orderId, customerName, customerEmail, amount, "card", "visa", null, cardId, 1, null, null, null, null, null, null, customerId, null, null);

        // Verifica se o orquestrador recebeu o token gerado e não o cardId original
        @SuppressWarnings("unchecked")
        ArgumentCaptor<Map<String, Object>> captor = ArgumentCaptor.forClass(Map.class);
        Mockito.verify(orchestrator).execute(any(), captor.capture(), anyString());
        
        Map<String, Object> capturedRequest = captor.getValue();
        assertEquals(generatedToken, capturedRequest.get("token"));
        assertEquals(cardId, capturedRequest.get("cardId"));
    }
}

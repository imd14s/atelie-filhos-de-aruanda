package com.atelie.ecommerce.application.service.payment;

import com.atelie.ecommerce.api.payment.dto.PaymentResponse;
import com.atelie.ecommerce.api.serviceengine.ServiceOrchestrator;
import com.atelie.ecommerce.api.serviceengine.ServiceResult;
import com.atelie.ecommerce.application.service.payment.dto.CreatePixPaymentRequest;
import com.atelie.ecommerce.domain.service.model.ServiceType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.env.Environment;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private ServiceOrchestrator orchestrator;

    @Mock
    private Environment env;

    @InjectMocks
    private PaymentService paymentService;

    @Test
    @DisplayName("Deve criar pagamento Pix com sucesso")
    void createPixPayment_Success() {
        UUID orderId = UUID.randomUUID();
        String email = "test@example.com";
        BigDecimal amount = new BigDecimal("100.00");
        CreatePixPaymentRequest request = new CreatePixPaymentRequest(orderId, email, "12345678909", amount);

        Map<String, Object> payload = new HashMap<>();
        payload.put("status", "pending");
        payload.put("mp_public_key_used", "TEST-123");
        payload.put("qr_code", "mock-qr");

        ServiceResult result = new ServiceResult(true, "mercadopago", payload, null);
        when(orchestrator.execute(eq(ServiceType.PAYMENT), anyMap(), eq("PRODUCTION"))).thenReturn(result);

        PaymentResponse response = paymentService.createPixPayment(request);

        assertNotNull(response);
        assertEquals("pending", response.status());
        assertEquals("mercadopago", response.provider());
        assertEquals(amount, response.amount());
        assertTrue(response.sandbox());
        assertEquals("mock-qr", response.metadata().get("qr_code"));

        verify(orchestrator).execute(eq(ServiceType.PAYMENT), anyMap(), eq("PRODUCTION"));
    }

    @Test
    @DisplayName("Deve disparar exceção quando o processamento de pagamento falha")
    void processPayment_Failure() {
        UUID orderId = UUID.randomUUID();
        BigDecimal amount = new BigDecimal("100.00");

        ServiceResult result = new ServiceResult(false, "mercadopago", Map.of("message", "Cartão recusado"), "ERROR");
        when(orchestrator.execute(eq(ServiceType.PAYMENT), anyMap(), eq("PRODUCTION"))).thenReturn(result);

        RuntimeException exception = assertThrows(RuntimeException.class, () ->
            paymentService.processPayment(orderId, "Maria", "maria@test.com", amount, "credit_card", "token123", null, 1, null)
        );

        assertTrue(exception.getMessage().contains("Falha ao processar pagamento com mercadopago: Cartão recusado"));
    }

    @Test
    @DisplayName("Deve processar reembolso com sucesso")
    void refundPayment_Success() {
        String paymentId = "PAY123";
        BigDecimal amount = new BigDecimal("50.00");

        ServiceResult result = new ServiceResult(true, "mercadopago", Map.of("status", "refunded"), null);
        when(orchestrator.execute(eq(ServiceType.PAYMENT), anyMap(), eq("PRODUCTION"))).thenReturn(result);

        ServiceResult response = paymentService.refundPayment(paymentId, amount);

        assertTrue(response.success());
        assertEquals("mercadopago", response.providerCode());
        assertEquals("refunded", response.payload().get("status"));
    }

    @Test
    @DisplayName("Deve identificar ambiente de produção quando a chave não começa com TEST-")
    void processPayment_ProductionEnvironment() {
        UUID orderId = UUID.randomUUID();
        BigDecimal amount = new BigDecimal("100.00");

        Map<String, Object> payload = new HashMap<>();
        payload.put("status", "approved");
        payload.put("mp_public_key_used", "APP_USR-123");

        ServiceResult result = new ServiceResult(true, "mercadopago", payload, null);
        when(orchestrator.execute(eq(ServiceType.PAYMENT), anyMap(), eq("PRODUCTION"))).thenReturn(result);

        PaymentResponse response = paymentService.processPayment(orderId, "Maria", "maria@test.com", amount, "pix", null, null, null, null);

        assertFalse(response.sandbox());
    }
}

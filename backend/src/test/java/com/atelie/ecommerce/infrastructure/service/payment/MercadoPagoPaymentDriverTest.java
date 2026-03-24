package com.atelie.ecommerce.infrastructure.service.payment;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.client.RestClientTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import java.util.stream.Stream;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import java.util.List;
import java.util.List;

@RestClientTest(MercadoPagoPaymentDriver.class)
class MercadoPagoPaymentDriverTest {

    @Autowired
    private MercadoPagoPaymentDriver driver;

    @Autowired
    private MockRestServiceServer server;

    private Map<String, Object> config;

    @BeforeEach
    void setUp() {
        config = new HashMap<>();
        config.put("mode", "sandbox");
        config.put("test_credentials", Map.of(
            "accessToken", "TEST-TOKEN",
            "publicKey", "TEST-PUBLIC-KEY"
        ));
    }

    @Test
    @DisplayName("Deve executar pagamento Pix com sucesso")
    void executePixPayment_Success() {
        Map<String, Object> request = new HashMap<>();
        request.put("payment_method_id", "pix");
        request.put("amount", new BigDecimal("150.00"));
        request.put("email", "customer@example.com");
        request.put("orderId", "ORDER-123");

        String mockResponse = """
            {
                "id": 123456789,
                "status": "pending",
                "status_detail": "pending_waiting_transfer",
                "point_of_interaction": {
                    "transaction_data": {
                        "qr_code": "mock-qr-code",
                        "qr_code_base64": "mock-base64"
                    }
                }
            }
            """;

        this.server.expect(requestTo("https://api.mercadopago.com/v1/payments"))
                .andExpect(method(org.springframework.http.HttpMethod.POST))
                .andRespond(withSuccess(mockResponse, MediaType.APPLICATION_JSON));

        Map<String, Object> result = driver.execute(request, config);

        assertNotNull(result, "Resultado não deve ser nulo");
        assertEquals("pending", result.get("status"));
        assertEquals("123456789", String.valueOf(result.get("external_id")));
        assertEquals("mock-qr-code", result.get("qr_code"));
    }

    @ParameterizedTest
    @MethodSource("paymentScenarios")
    @DisplayName("Deve executar pagamentos de cartão (Novo e Salvo) com os parâmetros corretos")
    void executeCardPayments_DDT(PaymentScenario scenario) {
        // Arranjo
        this.server.expect(requestTo("https://api.mercadopago.com/v1/payments"))
                .andExpect(method(org.springframework.http.HttpMethod.POST))
                .andExpect(jsonPath("$.transaction_amount").value(scenario.amount().doubleValue()))
                .andExpect(jsonPath("$.installments").value(scenario.installments()))
                .andExpect(request -> {
                    String body = request.getBody().toString();
                    if (scenario.expectedToken() != null) {
                        assertTrue(body.contains("\"token\":\"" + scenario.expectedToken() + "\""), "Deve conter token");
                    }
                    if (scenario.expectedCardId() != null) {
                        assertFalse(body.contains("\"card_id\""), "Não deve conter card_id na raiz do payload");
                    }
                    if (scenario.expectedPayerId() != null) {
                        assertTrue(body.contains("\"id\":\"" + scenario.expectedPayerId() + "\""), "Deve conter payer.id");
                    }
                })
                .andRespond(withSuccess("{\"id\": 123, \"status\": \"approved\"}", MediaType.APPLICATION_JSON));

        // Execução
        Map<String, Object> result = driver.execute(scenario.request(), config);

        // Asserção
        assertNotNull(result);
        assertEquals("approved", result.get("status"));
    }

    static Stream<PaymentScenario> paymentScenarios() {
        return Stream.of(
            // Cenário 1: Novo Cartão (Fluxo atual funcional)
            new PaymentScenario(
                "Novo Cartão",
                Map.of(
                    "payment_method_id", "credit_card",
                    "amount", new BigDecimal("100.00"),
                    "token", "c_token_123",
                    "installments", 1
                ),
                new BigDecimal("100.00"), 1, "c_token_123", null, null
            ),
            // Cenário 2: Cartão Salvo (Fluxo que falha atualmente)
            new PaymentScenario(
                "Cartão Salvo",
                Map.of(
                    "payment_method_id", "credit_card",
                    "amount", new BigDecimal("250.00"),
                    "cardId", "card_saved_999",
                    "payer_id", "cust_123",
                    "installments", 2
                ),
                new BigDecimal("250.00"), 2, null, "card_saved_999", "cust_123"
            ),
            // Cenário 3: Issuer ID Inválido (Deve ser ignorado)
            new PaymentScenario(
                "Issuer Inválido",
                Map.of(
                    "payment_method_id", "credit_card",
                    "amount", new BigDecimal("150.00"),
                    "token", "token_abc",
                    "issuer_id", "0",
                    "installments", 1
                ),
                new BigDecimal("150.00"), 1, "token_abc", null, null
            )
        );
    }

    record PaymentScenario(
        String name,
        Map<String, Object> request,
        BigDecimal amount,
        int installments,
        String expectedToken,
        String expectedCardId,
        String expectedPayerId
    ) {}

    @Test
    @DisplayName("Deve executar estorno com sucesso")
    void executeRefund_Success() {
        Map<String, Object> request = new HashMap<>();
        request.put("action", "REFUND");
        request.put("paymentId", "123456789");
        request.put("amount", new BigDecimal("50.00"));

        String mockResponse = """
            {
                "id": 555,
                "status": "refunded"
            }
            """;

        this.server.expect(requestTo("https://api.mercadopago.com/v1/payments/123456789/refunds"))
                .andExpect(method(org.springframework.http.HttpMethod.POST))
                .andRespond(withSuccess(mockResponse, MediaType.APPLICATION_JSON));

        Map<String, Object> result = driver.execute(request, config);

        assertNotNull(result, "Resultado não deve ser nulo");
        assertEquals("refunded", result.get("status"));
        assertEquals("555", String.valueOf(result.get("refund_id")));
    }

    @Test
    @DisplayName("Deve tratar erro na API do Mercado Pago")
    void executePayment_ApiError() {
        Map<String, Object> request = new HashMap<>();
        request.put("payment_method_id", "pix");
        request.put("amount", new BigDecimal("100.00"));

        config.put("mode", "production");
        this.server.expect(requestTo("https://api.mercadopago.com/v1/payments"))
                .andRespond(withStatus(HttpStatus.BAD_REQUEST).body("{\"message\": \"Invalid amount\"}"));

        Map<String, Object> result = driver.execute(request, config);

        assertNotNull(result, "Resultado de erro não deve ser nulo");
        assertTrue(result.containsKey("error") && (Boolean) result.get("error"), "Deve conter flag de erro");
    }
}

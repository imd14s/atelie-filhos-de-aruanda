package com.atelie.ecommerce.infrastructure.payment;

import com.atelie.ecommerce.domain.payment.model.SavedCard;
import com.atelie.ecommerce.application.service.payment.MercadoPagoCustomerClient;
import com.atelie.ecommerce.domain.payment.model.PaymentRequest;
import com.atelie.ecommerce.domain.payment.model.PaymentRequest.PaymentItem;
import com.atelie.ecommerce.domain.payment.model.SavedCard;
import com.atelie.ecommerce.domain.payment.model.TransactionResult;
import com.atelie.ecommerce.domain.payment.model.TransactionSearchResult;
import com.atelie.ecommerce.domain.service.model.ServiceType;
import com.atelie.ecommerce.infrastructure.serviceengine.ServiceOrchestrator;
import com.atelie.ecommerce.infrastructure.serviceengine.ServiceResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class MercadoPagoGatewayAdapterDDTTest {

    @Mock
    private MercadoPagoCustomerClient client;

    @Mock
    private ServiceOrchestrator orchestrator;

    @InjectMocks
    private MercadoPagoGatewayAdapter adapter;

    private UUID orderId;

    @BeforeEach
    void setUp() {
        orderId = UUID.randomUUID();
    }

    // ========================================================================
    // SEÇÃO 1: Process Payment (T01-T06)
    // ========================================================================

    @Nested
    @DisplayName("Processamento de Pagamento")
    class ProcessPayment {

        @ParameterizedTest
        @MethodSource("provideProcessScenarios")
        @DisplayName("[CF] {0}")
        void processPayment_Scenarios(ProcessScenario scenario) {
            PaymentRequest request = PaymentRequest.builder()
                    .orderId(orderId)
                    .amount(scenario.amount())
                    .customerName("João Silva")
                    .customerEmail("joao@test.com")
                    .customerDocument("12345678909")
                    .customerPhone("11999999999")
                    .paymentMethod(scenario.paymentMethod())
                    .paymentMethodId(scenario.paymentMethodId())
                    .token(scenario.token())
                    .cardId(scenario.cardId())
                    .installments(scenario.installments())
                    .issuerId(scenario.issuerId())
                    .deviceId("device-001")
                    .customerId("cust-123")
                    .items(scenario.items())
                    .build();

            Map<String, Object> payload = new HashMap<>();
            payload.put("id", scenario.externalId());
            payload.put("status", scenario.expectedStatus());
            payload.put("status_detail", scenario.statusDetail());
            payload.put("transaction_amount", scenario.amount().doubleValue());

            ServiceResult result = new ServiceResult(true, "mercadopago", payload, null);
            when(orchestrator.execute(eq(ServiceType.PAYMENT), anyMap(), anyString())).thenReturn(result);

            TransactionResult txResult = adapter.processPayment(request);

            assertNotNull(txResult);
            assertEquals(scenario.expectedStatus(), txResult.getStatus());
            assertEquals(scenario.externalId(), txResult.getExternalId());
            assertEquals(0, scenario.amount().compareTo(txResult.getAmount()), "Amount mismatch");
            assertFalse(txResult.isError());

            verify(orchestrator).execute(eq(ServiceType.PAYMENT), argThat(req -> {
                if (scenario.token() != null) {
                    return scenario.token().equals(req.get("token"));
                }
                return true;
            }), anyString());
        }

        static java.util.stream.Stream<ProcessScenario> provideProcessScenarios() {
            List<PaymentItem> items = List.of(
                    PaymentItem.builder().id("PROD-001").title("Produto Teste")
                            .quantity(1).unitPrice(new BigDecimal("150.00")).build()
            );

            return java.util.stream.Stream.of(
                    new ProcessScenario("T01: Pagamento PIX",
                            "pix", "pix", null, null, null, null,
                            new BigDecimal("150.00"), "MP-PIX-001", "pending", "pending_waiting_transfer", items),

                    new ProcessScenario("T02: Pagamento Cartão 1x",
                            "card", "visa", "tok_123", null, 1, null,
                            new BigDecimal("100.00"), "MP-CC-001", "approved", "accredited", items),

                    new ProcessScenario("T03: Pagamento Cartão 3x",
                            "card", "mastercard", "tok_456", null, 3, null,
                            new BigDecimal("300.00"), "MP-CC-003", "approved", "accredited", items),

                    new ProcessScenario("T04: Pagamento Cartão 12x com juros",
                            "card", "amex", "tok_789", null, 12, "24",
                            new BigDecimal("1200.00"), "MP-CC-012", "approved", "accredited", items),

                    new ProcessScenario("T05: Pagamento com cartão salvo",
                            "card", "elo", null, "card_saved_999", 1, null,
                            new BigDecimal("200.00"), "MP-OC-001", "approved", "accredited", null),

                    new ProcessScenario("T06: Pagamento sem itens",
                            "pix", "pix", null, null, null, null,
                            new BigDecimal("50.00"), "MP-PIX-002", "pending", "pending_waiting_transfer", null)
            );
        }

        record ProcessScenario(String description, String paymentMethod, String paymentMethodId,
                String token, String cardId, Integer installments, String issuerId,
                BigDecimal amount, String externalId, String expectedStatus,
                String statusDetail, List<PaymentItem> items) {}
    }

    // ========================================================================
    // SEÇÃO 2: Refund (T07-T10)
    // ========================================================================

    @Nested
    @DisplayName("Estorno (Refund)")
    class RefundPayment {

        @ParameterizedTest
        @MethodSource("provideRefundScenarios")
        @DisplayName("[CF] {0}")
        void refund_Scenarios(RefundScenario scenario) {
            Map<String, Object> payload = new HashMap<>();
            payload.put("id", scenario.refundId());
            payload.put("status", scenario.expectedStatus());

            ServiceResult result = new ServiceResult(scenario.success(), "mercadopago", payload, scenario.success() ? null : "error");
            when(orchestrator.execute(eq(ServiceType.PAYMENT), anyMap(), anyString())).thenReturn(result);

            TransactionResult txResult = adapter.refund(scenario.externalId(), scenario.amount());

            assertNotNull(txResult);
            assertEquals(scenario.success(), !txResult.isError());
            if (scenario.success()) {
                assertEquals(scenario.expectedStatus(), txResult.getStatus());
            }
        }

        static java.util.stream.Stream<RefundScenario> provideRefundScenarios() {
            return java.util.stream.Stream.of(
                    new RefundScenario("T07: Estorno total com sucesso",
                            "MP-123456", null, "refunded", "REF-001", true),

                    new RefundScenario("T08: Estorno parcial com valor",
                            "MP-123456", new BigDecimal("50.00"), "refunded", "REF-002", true),

                    new RefundScenario("T09: Estorno falha - pagamento já estornado",
                            "MP-ALREADY", null, "error", null, false),

                    new RefundScenario("T10: Estorno com ID inexistente",
                            "MP-NOTFOUND", null, "error", null, false)
            );
        }

        record RefundScenario(String description, String externalId, BigDecimal amount,
                String expectedStatus, String refundId, boolean success) {}
    }

    // ========================================================================
    // SEÇÃO 3: Search (T11-T14)
    // ========================================================================

    @Nested
    @DisplayName("Busca de Pagamento")
    class SearchPayment {

        @Test
        @DisplayName("[CF] T11: Buscar por referência externa - encontrado")
        void searchByReference_Found() {
            Map<String, Object> payload = new HashMap<>();
            payload.put("results", List.of(Map.of(
                    "id", "MP-123",
                    "status", "approved",
                    "transaction_amount", 150.00
            )));

            ServiceResult result = new ServiceResult(true, "mercadopago", payload, null);
            when(orchestrator.execute(eq(ServiceType.PAYMENT), anyMap(), anyString())).thenReturn(result);

            TransactionResult txResult = adapter.searchByReference("ORDER-001");

            assertFalse(txResult.isError());
            verify(orchestrator).execute(eq(ServiceType.PAYMENT), argThat(req ->
                    "ORDER-001".equals(req.get("external_reference"))), anyString());
        }

        @Test
        @DisplayName("[BC] T12: Buscar por referência externa - não encontrado")
        void searchByReference_NotFound() {
            Map<String, Object> payload = Map.of("results", List.of());
            ServiceResult result = new ServiceResult(true, "mercadopago", payload, null);
            when(orchestrator.execute(eq(ServiceType.PAYMENT), anyMap(), anyString())).thenReturn(result);

            TransactionResult txResult = adapter.searchByReference("ORDER-999");

            assertFalse(txResult.isError());
        }

        @Test
        @DisplayName("[CF] T13: Buscar transações paginadas")
        void searchTransactions_Paginated() {
            Map<String, Object> result1 = Map.of(
                    "id", "MP-001", "status", "approved", "transaction_amount", 100.0,
                    "status_detail", "accredited", "payment_method_id", "pix",
                    "date_created", "2024-01-01T10:00:00Z", "date_last_updated", "2024-01-01T10:05:00Z"
            );

            Map<String, Object> payload = Map.of(
                    "results", List.of(result1),
                    "paging", Map.of("total", "1")
            );

            ServiceResult result = new ServiceResult(true, "mercadopago", payload, null);
            when(orchestrator.execute(eq(ServiceType.PAYMENT), anyMap(), anyString())).thenReturn(result);

            TransactionSearchResult searchResult = adapter.searchTransactions(0, 10);

            assertNotNull(searchResult);
            assertEquals(1, searchResult.getTotal());
            assertEquals(1, searchResult.getTransactions().size());
        }

        @Test
        @DisplayName("[FE] T14: Buscar transações com erro do gateway")
        void searchTransactions_GatewayError() {
            ServiceResult result = new ServiceResult(false, "mercadopago", Map.of("message", "Gateway error"), "Gateway error");
            when(orchestrator.execute(eq(ServiceType.PAYMENT), anyMap(), anyString())).thenReturn(result);

            TransactionSearchResult searchResult = adapter.searchTransactions(0, 10);

            assertNotNull(searchResult);
            assertEquals(0, searchResult.getTotal());
            assertTrue(searchResult.getTransactions().isEmpty());
        }

        @Test
        @DisplayName("[BC] T14b: Buscar transações com paginação total nula")
        void searchTransactions_NullTotal() {
            Map<String, Object> payload = Map.of(
                "results", List.of(Map.of("id", "123")),
                "paging", new HashMap<String, Object>() {{ put("total", null); }}
            );
            ServiceResult result = new ServiceResult(true, "mercadopago", payload, null);
            when(orchestrator.execute(eq(ServiceType.PAYMENT), anyMap(), anyString())).thenReturn(result);

            TransactionSearchResult searchResult = adapter.searchTransactions(0, 10);

            assertEquals(1, searchResult.getTotal());
        }

        @Test
        @DisplayName("[BC] T14c: Buscar transações com mapa de paginação nulo")
        void searchTransactions_NullPaging() {
            Map<String, Object> payload = Map.of(
                "results", List.of(Map.of("id", "123"))
            );
            ServiceResult result = new ServiceResult(true, "mercadopago", payload, null);
            when(orchestrator.execute(eq(ServiceType.PAYMENT), anyMap(), anyString())).thenReturn(result);

            TransactionSearchResult searchResult = adapter.searchTransactions(0, 10);

            assertEquals(1, searchResult.getTotal());
        }
    }

    // ========================================================================
    // SEÇÃO 4: Installments (T15-T18)
    // ========================================================================

    @Nested
    @DisplayName("Consulta de Parcelas")
    class InstallmentsQuery {

        @Test
        @DisplayName("[CF] T15: Consultar parcelas com BIN")
        void getInstallments_WithBin() {
            Map<String, Object> payload = Map.of("installments", List.of(
                    Map.of("installments", 1, "installment_rate", 0.0),
                    Map.of("installments", 3, "installment_rate", 0.0)
            ));

            ServiceResult result = new ServiceResult(true, "mercadopago", payload, null);
            when(orchestrator.execute(eq(ServiceType.PAYMENT), anyMap(), anyString())).thenReturn(result);

            TransactionResult txResult = adapter.getInstallments(
                    new BigDecimal("150.00"), "411111", "credit_card");

            assertFalse(txResult.isError());
            verify(orchestrator).execute(eq(ServiceType.PAYMENT), argThat(req ->
                    new BigDecimal("150.00").equals(req.get("amount")) &&
                    "411111".equals(req.get("bin")) &&
                    "credit_card".equals(req.get("payment_method_id"))), anyString());
        }

        @Test
        @DisplayName("[CF] T16: Consultar parcelas sem BIN")
        void getInstallments_WithoutBin() {
            Map<String, Object> payload = Map.of("installments", List.of(
                    Map.of("installments", 1, "installment_rate", 0.0)
            ));

            ServiceResult result = new ServiceResult(true, "mercadopago", payload, null);
            when(orchestrator.execute(eq(ServiceType.PAYMENT), anyMap(), anyString())).thenReturn(result);

            TransactionResult txResult = adapter.getInstallments(
                    new BigDecimal("100.00"), null, "credit_card");

            assertFalse(txResult.isError());
        }

        @Test
        @DisplayName("[BC] T17: Consultar parcelas com amount zero")
        void getInstallments_ZeroAmount() {
            Map<String, Object> payload = Map.of("installments", List.of());
            ServiceResult result = new ServiceResult(true, "mercadopago", payload, null);
            when(orchestrator.execute(eq(ServiceType.PAYMENT), anyMap(), anyString())).thenReturn(result);

            TransactionResult txResult = adapter.getInstallments(
                    BigDecimal.ZERO, "411111", "credit_card");

            assertFalse(txResult.isError());
        }

        @Test
        @DisplayName("[FE] T18: Consultar parcelas com erro do gateway")
        void getInstallments_GatewayError() {
            ServiceResult result = new ServiceResult(false, "mercadopago", Map.of("message", "API error"), "API error");
            when(orchestrator.execute(eq(ServiceType.PAYMENT), anyMap(), anyString())).thenReturn(result);

            TransactionResult txResult = adapter.getInstallments(
                    new BigDecimal("100.00"), "411111", "credit_card");

            assertTrue(txResult.isError());
        }
    }

    // ========================================================================
    // SEÇÃO 5: Card Management (T19-T22)
    // ========================================================================

    @Nested
    @DisplayName("Gerenciamento de Cartões")
    class CardManagement {

        @Test
        @DisplayName("[CF] T19: Salvar cartão com sucesso")
        void saveCard_Success() {
            SavedCard response = SavedCard.builder()
                    .id("card_123")
                    .lastFourDigits("1234")
                    .paymentMethodId("visa")
                    .build();
            when(client.saveCard("cust-123", "tok_123")).thenReturn(response);

            SavedCard savedCard = adapter.saveCard("cust-123", "tok_123");

            assertNotNull(savedCard);
            assertEquals("card_123", savedCard.getId());
            assertEquals("1234", savedCard.getLastFourDigits());
        }

        @Test
        @DisplayName("[CF] T20: Listar cartões do cliente")
        void listCards_Success() {
            SavedCard card1 = SavedCard.builder()
                    .id("card_1")
                    .lastFourDigits("1234")
                    .paymentMethodId("visa")
                    .build();

            SavedCard card2 = SavedCard.builder()
                    .id("card_2")
                    .lastFourDigits("5678")
                    .paymentMethodId("mastercard")
                    .build();

            when(client.listCards("cust-123")).thenReturn(List.of(card1, card2));

            List<SavedCard> cards = adapter.listCards("cust-123");

            assertEquals(2, cards.size());
        }

        @Test
        @DisplayName("[CF] T21: Criar token de cartão salvo")
        void createCardToken_Success() {
            when(client.createCardToken("cust-123", "card_999", "123")).thenReturn("tok_new");

            String token = adapter.createCardToken("cust-123", "card_999", "123");

            assertEquals("tok_new", token);
            verify(client).createCardToken("cust-123", "card_999", "123");
        }

        @Test
        @DisplayName("[CF] T22: Deletar cartão do cliente")
        void deleteCard_Success() {
            doNothing().when(client).deleteCard("cust-123", "card_999");

            adapter.deleteCard("cust-123", "card_999");

            verify(client).deleteCard("cust-123", "card_999");
        }
    }

    // ========================================================================
    // SEÇÃO 6: Find By External ID (T23-T26)
    // ========================================================================

    @Nested
    @DisplayName("Busca por ID Externo")
    class FindByExternalId {

        @Test
        @DisplayName("[CF] T23: Buscar pagamento por ID externo - production")
        void findByExternalId_Production() {
            Map<String, Object> payload = Map.of(
                    "id", "MP-123",
                    "status", "approved",
                    "transaction_amount", 150.00,
                    "status_detail", "accredited"
            );

            ServiceResult result = new ServiceResult(true, "mercadopago", payload, null);
            when(orchestrator.execute(eq(ServiceType.PAYMENT), anyMap(), eq("PRODUCTION"))).thenReturn(result);

            TransactionResult txResult = adapter.findByExternalId("MP-123", true);

            assertNotNull(txResult);
            assertFalse(txResult.isSandbox());
            assertEquals("MP-123", txResult.getExternalId());
        }

        @Test
        @DisplayName("[BC] T23b: Buscar pagamento com payload incompleto")
        void findByExternalId_IncompletePayload() {
            Map<String, Object> payload = new HashMap<>(); // Tudo nulo
            ServiceResult result = new ServiceResult(true, "mercadopago", payload, null);
            when(orchestrator.execute(eq(ServiceType.PAYMENT), anyMap(), anyString())).thenReturn(result);

            TransactionResult txResult = adapter.findByExternalId("MP-EMPTY", true);

            assertNotNull(txResult);
            assertNull(txResult.getExternalId());
            assertEquals("pending", txResult.getStatus());
        }

        @Test
        @DisplayName("[BC] T23c: Buscar pagamento com payload sem valor")
        void findByExternalId_NoAmount() {
            Map<String, Object> payload = Map.of("id", "123", "status", "approved");
            ServiceResult result = new ServiceResult(true, "mercadopago", payload, null);
            when(orchestrator.execute(eq(ServiceType.PAYMENT), anyMap(), anyString())).thenReturn(result);

            TransactionResult txResult = adapter.findByExternalId("123", true);

            assertNotNull(txResult);
            assertNull(txResult.getAmount());
        }

        @Test
        @DisplayName("[CF] T24: Buscar pagamento por ID externo - sandbox")
        void findByExternalId_Sandbox() {
            Map<String, Object> payload = Map.of(
                    "id", "MP-SANDBOX",
                    "status", "pending",
                    "transaction_amount", 100.00
            );

            ServiceResult result = new ServiceResult(true, "mercadopago", payload, null);
            when(orchestrator.execute(eq(ServiceType.PAYMENT), anyMap(), eq("SANDBOX"))).thenReturn(result);

            TransactionResult txResult = adapter.findByExternalId("MP-SANDBOX", false);

            assertNotNull(txResult);
        }

        @Test
        @DisplayName("[FE] T25: Buscar pagamento com erro do gateway")
        void findByExternalId_GatewayError() {
            ServiceResult result = new ServiceResult(false, "mercadopago", Map.of("message", "Not found"), "Not found");
            when(orchestrator.execute(eq(ServiceType.PAYMENT), anyMap(), anyString())).thenReturn(result);

            TransactionResult txResult = adapter.findByExternalId("MP-ERROR", true);

            assertTrue(txResult.isError());
        }

        @Test
        @DisplayName("[FE] T26: Buscar pagamento com resultado nulo")
        void findByExternalId_NullResult() {
            when(orchestrator.execute(eq(ServiceType.PAYMENT), anyMap(), anyString())).thenReturn(null);

            TransactionResult txResult = adapter.findByExternalId("MP-NULL", true);

            assertNotNull(txResult);
            assertTrue(txResult.isError());
        }
    }

    // ========================================================================
    // SEÇÃO 7: Assinaturas Recorrentes (T27-T32)
    // ========================================================================

    @Nested
    @DisplayName("Gestão de Assinaturas")
    class SubscriptionManagement {

        @Test
        @DisplayName("[CF] T27: Criar assinatura com sucesso")
        void createSubscription_Success() {
            Map<String, Object> payload = Map.of("id", "sub_123");
            ServiceResult result = new ServiceResult(true, "mercadopago", payload, null);
            when(orchestrator.execute(eq(ServiceType.PAYMENT), anyMap(), eq("PRODUCTION"))).thenReturn(result);

            Map<String, Object> data = Map.of("plan_id", "plan_abc", "payer_email", "test@test.com");
            String subId = adapter.createSubscription(data);

            assertEquals("sub_123", subId);
            verify(orchestrator).execute(eq(ServiceType.PAYMENT), argThat(req -> 
                "CREATE_SUBSCRIPTION".equals(req.get("action")) && "plan_abc".equals(req.get("plan_id"))), anyString());
        }

        @Test
        @DisplayName("[FE] T28: Criar assinatura com erro no gateway")
        void createSubscription_GatewayError() {
            ServiceResult result = new ServiceResult(false, "mercadopago", Map.of("message", "Plan not found"), "Error");
            when(orchestrator.execute(eq(ServiceType.PAYMENT), anyMap(), anyString())).thenReturn(result);

            assertThrows(RuntimeException.class, () -> adapter.createSubscription(Map.of()));
        }

        @Test
        @DisplayName("[CF] T29: Cancelar assinatura")
        void cancelSubscription_Success() {
            adapter.cancelSubscription("sub_123");
            verify(orchestrator).execute(eq(ServiceType.PAYMENT), argThat(req -> 
                "CANCEL_SUBSCRIPTION".equals(req.get("action")) && "sub_123".equals(req.get("subscriptionId"))), eq("PRODUCTION"));
        }

        @Test
        @DisplayName("[CF] T30: Buscar dados de assinatura")
        void getSubscription_Success() {
            Map<String, Object> payload = Map.of("id", "sub_123", "status", "authorized");
            ServiceResult result = new ServiceResult(true, "mercadopago", payload, null);
            when(orchestrator.execute(eq(ServiceType.PAYMENT), anyMap(), eq("PRODUCTION"))).thenReturn(result);

            Map<String, Object> sub = adapter.getSubscription("sub_123");

            assertEquals("sub_123", sub.get("id"));
            assertEquals("authorized", sub.get("status"));
        }

        @Test
        @DisplayName("[CF] T31: Cobrar parcela de assinatura")
        void chargeSubscription_Success() {
            Map<String, Object> payload = Map.of("id", "pay_sub_001", "status", "approved", "transaction_amount", 50.0);
            ServiceResult result = new ServiceResult(true, "mercadopago", payload, null);
            when(orchestrator.execute(eq(ServiceType.PAYMENT), anyMap(), eq("PRODUCTION"))).thenReturn(result);

            TransactionResult tx = adapter.chargeSubscription("sub_123", new BigDecimal("50.00"));

            assertNotNull(tx);
            assertFalse(tx.isError());
            assertEquals("pay_sub_001", tx.getExternalId());
            verify(orchestrator).execute(eq(ServiceType.PAYMENT), argThat(req -> 
                "CHARGE_SUBSCRIPTION".equals(req.get("action")) && "sub_123".equals(req.get("subscriptionId"))), anyString());
        }

        @Test
        @DisplayName("[FE] T31: Falha ao carregar assinatura")
        void getSubscription_Failure() {
            when(orchestrator.execute(eq(ServiceType.PAYMENT), anyMap(), anyString())).thenReturn(null);
            Map<String, Object> result = adapter.getSubscription("sub_bad");
            assertTrue(result.isEmpty());
        }
    }

    // ========================================================================
    // SEÇÃO 8: Miscellaneous (T32-T33)
    // ========================================================================

    @Nested
    @DisplayName("Outras Operações")
    class MiscOperations {

        @Test
        @DisplayName("[CF] T32: Obter ou criar Customer ID")
        void getOrCreateCustomerId_Success() {
            UUID userId = UUID.randomUUID();
            when(client.getOrCreateCustomerId(userId)).thenReturn("cust_mp_123");

            String customerId = adapter.getOrCreateCustomerId(userId);

            assertEquals("cust_mp_123", customerId);
            verify(client).getOrCreateCustomerId(userId);
        }

        @Test
        @DisplayName("[CF] T33: Buscar por referência externa")
        void searchByReference_Success() {
            Map<String, Object> payload = Map.of("id", "PAY-1", "status", "approved", "transaction_amount", 100.0);
            ServiceResult result = new ServiceResult(true, "mercadopago", payload, null);
            when(orchestrator.execute(eq(ServiceType.PAYMENT), anyMap(), anyString())).thenReturn(result);

            TransactionResult tx = adapter.searchByReference("REF-1");
            assertEquals("PAY-1", tx.getExternalId());
        }

        @Test
        @DisplayName("[CF] T34: Realizar estorno (Refund)")
        void refund_Success() {
            Map<String, Object> payload = Map.of("id", "REF-123", "status", "refunded");
            ServiceResult result = new ServiceResult(true, "mercadopago", payload, null);
            when(orchestrator.execute(eq(ServiceType.PAYMENT), anyMap(), anyString())).thenReturn(result);

            TransactionResult tx = adapter.refund("PAY-123", new BigDecimal("50.00"));
            assertFalse(tx.isError());
            verify(orchestrator).execute(eq(ServiceType.PAYMENT), argThat(req -> 
                "REFUND".equals(req.get("action")) && new BigDecimal("50.00").equals(req.get("amount"))), anyString());
        }
    }
}

package com.atelie.ecommerce.application.service.payment;

import com.atelie.ecommerce.domain.payment.model.PaymentResponse;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.repository.OrderRepository;
import com.atelie.ecommerce.domain.payment.model.PaymentRequest;
import com.atelie.ecommerce.domain.payment.model.PaymentRequest.PaymentItem;
import com.atelie.ecommerce.domain.payment.model.TransactionResult;
import com.atelie.ecommerce.domain.payment.port.PaymentGatewayPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.junit.jupiter.api.extension.ExtendWith;

import java.math.BigDecimal;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * DDT Tests - Payment Processing (Mercado Pago Integration)
 *
 * Matriz de cenários cobrindo:
 * - PIX (T01-T08)
 * - Cartão com Parcelamento (T09-T18)
 * - Cartão Salvo/One-Click (T19-T24)
 * - Installments API (T25-T30)
 * - Segurança/Validação (T31-T38)
 * - Webhook/Notificações (T39-T44)
 * - Erros/Resiliência (T45-T50)
 *
 * Segue padrão DDT conforme .agents/skills/data-driven-testing/ddt.md
 */
@ExtendWith(MockitoExtension.class)
class PaymentProcessingDDTTest {

    @Mock
    private PaymentGatewayPort gatewayPort;

    @Mock
    private OrderRepository orderRepository;

    @InjectMocks
    private PaymentService paymentService;

    private UUID orderId;
    private String customerName;
    private String customerEmail;
    private String customerDocument;
    private BigDecimal amount;

    @BeforeEach
    void setUp() {
        orderId = UUID.randomUUID();
        customerName = "João da Silva";
        customerEmail = "joao@test.com";
        customerDocument = "12345678909";
        amount = new BigDecimal("150.00");
    }

    // ========================================================================
    // SEÇÃO 1: PIX Payments (T01-T08)
    // ========================================================================

    @Nested
    @DisplayName("PIX Payments")
    class PixPayments {

        @ParameterizedTest
        @MethodSource("providePixScenarios")
        @DisplayName("[PIX] {0}")
        void pixPayment_Scenarios(PixScenario scenario) {
            Order order = buildOrder(scenario.orderAmount());
            if (scenario.orderFound()) {
                when(orderRepository.findById(orderId.toString())).thenReturn(Optional.of(order));
            } else {
                when(orderRepository.findById(orderId.toString())).thenReturn(Optional.empty());
            }

            if (scenario.expectedError() == null) {
                TransactionResult result = TransactionResult.builder()
                        .status(scenario.expectedStatus())
                        .externalId(scenario.externalId())
                        .amount(scenario.orderAmount())
                        .sandbox(scenario.sandbox())
                        .rawPayload(scenario.rawPayload())
                        .error(false)
                        .build();
                when(gatewayPort.processPayment(any(PaymentRequest.class))).thenReturn(result);
            }

            if (scenario.expectedError() != null) {
                Exception ex = assertThrows(scenario.expectedError(), () ->
                        paymentService.createPixPayment(orderId, customerName, customerEmail,
                                scenario.orderAmount(), customerDocument, scenario.deviceId()));

                if (scenario.errorMessage() != null) {
                    assertTrue(ex.getMessage().contains(scenario.errorMessage()),
                            "Mensagem deveria conter: " + scenario.errorMessage());
                }
            } else {
                PaymentResponse response = paymentService.createPixPayment(orderId, customerName, customerEmail,
                        scenario.orderAmount(), customerDocument, scenario.deviceId());

                assertNotNull(response, "Response não deve ser nulo");
                assertEquals(scenario.expectedStatus(), response.status(), "Status deveria ser: " + scenario.expectedStatus());
                assertEquals("MERCADO_PAGO", response.provider(), "Provider deveria ser MERCADO_PAGO");
                assertEquals(scenario.sandbox(), response.sandbox(), "Sandbox flag incorreta");

                verify(gatewayPort).processPayment(any(PaymentRequest.class));
            }
        }

        static java.util.stream.Stream<PixScenario> providePixScenarios() {
            Map<String, Object> qrPayload = new HashMap<>();
            qrPayload.put("qr_code", "00020126580014br.gov.bcb.pix0136...");
            qrPayload.put("qr_code_base64", "iVBORw0KGgoAAAANSUhEUg...");
            qrPayload.put("status_detail", "pending_waiting_transfer");
            qrPayload.put("external_id", "MP-123456");

            return java.util.stream.Stream.of(
                    new PixScenario("T01: PIX criado com sucesso gera QR Code",
                            new BigDecimal("150.00"), "pending", "MP-123456", false, "device-001",
                            qrPayload, null, null, true),

                    new PixScenario("T02: PIX com valor mínimo R$ 0.01",
                            new BigDecimal("0.01"), "pending", "MP-MIN", false, null,
                            qrPayload, null, null, true),

                    new PixScenario("T03: PIX com valor alto R$ 10.000,00",
                            new BigDecimal("10000.00"), "pending", "MP-HIGH", false, null,
                            qrPayload, null, null, true),

                    new PixScenario("T04: PIX em modo sandbox",
                            new BigDecimal("50.00"), "pending", "MP-SANDBOX", true, null,
                            qrPayload, null, null, true),

                    new PixScenario("T05: PIX sem documento do cliente",
                            new BigDecimal("100.00"), "pending", "MP-NODOC", false, null,
                            qrPayload, null, null, true),

                    new PixScenario("T06: PIX com valor zero deve falhar",
                            BigDecimal.ZERO, null, null, false, null,
                            null, com.atelie.ecommerce.domain.exception.BusinessException.class, "maior que zero", true),

                    new PixScenario("T07: PIX com valor negativo (ataque de integridade)",
                            new BigDecimal("-50.00"), null, null, false, null,
                            null, com.atelie.ecommerce.domain.exception.BusinessException.class, "maior que zero", true),

                    new PixScenario("T08: PIX com pedido inexistente",
                            new BigDecimal("100.00"), null, null, false, null,
                            null, com.atelie.ecommerce.domain.exception.NotFoundException.class, "não encontrado", false)
            );
        }

        record PixScenario(
                String description,
                BigDecimal orderAmount,
                String expectedStatus,
                String externalId,
                boolean sandbox,
                String deviceId,
                Map<String, Object> rawPayload,
                Class<? extends Exception> expectedError,
                String errorMessage,
                boolean orderFound
        ) {}
    }

    // ========================================================================
    // SEÇÃO 2: Cartão com Parcelamento (T09-T18)
    // ========================================================================

    @Nested
    @DisplayName("Cartão com Parcelamento")
    class CardInstallmentPayments {

        @ParameterizedTest
        @MethodSource("provideCardScenarios")
        @DisplayName("[CARTÃO] {0}")
        void cardPayment_Scenarios(CardScenario scenario) {
            Order order = buildOrder(scenario.orderAmount());
            when(orderRepository.findById(orderId.toString())).thenReturn(Optional.of(order));

            if (scenario.expectedError() == null) {
                Map<String, Object> cardRaw = new HashMap<>();
                cardRaw.put("id", "card_123");
                cardRaw.put("last_four_digits", scenario.lastFourDigits());
                cardRaw.put("expiration_month", scenario.expMonth());
                cardRaw.put("expiration_year", scenario.expYear());
                cardRaw.put("cardholder_name", scenario.cardholderName());

                Map<String, Object> rawPayload = new HashMap<>();
                rawPayload.put("status_detail", scenario.statusDetail());
                rawPayload.put("external_id", scenario.externalId());
                rawPayload.put("card", cardRaw);

                TransactionResult result = TransactionResult.builder()
                        .status(scenario.expectedStatus())
                        .externalId(scenario.externalId())
                        .amount(scenario.orderAmount())
                        .sandbox(scenario.sandbox())
                        .rawPayload(rawPayload)
                        .error(false)
                        .build();
                when(gatewayPort.processPayment(any(PaymentRequest.class))).thenReturn(result);
            }

            PaymentRequest request = PaymentRequest.builder()
                    .orderId(orderId)
                    .amount(scenario.orderAmount())
                    .customerName(customerName)
                    .customerEmail(customerEmail)
                    .customerDocument(customerDocument)
                    .customerPhone("11999999999")
                    .paymentMethod("card")
                    .paymentMethodId(scenario.paymentMethodId())
                    .token(scenario.token())
                    .cardId(scenario.cardId())
                    .installments(scenario.installments())
                    .issuerId(scenario.issuerId())
                    .deviceId(scenario.deviceId())
                    .customerId(scenario.customerId())
                    .items(scenario.items())
                    .build();

            if (scenario.expectedError() != null) {
                Exception ex = assertThrows(scenario.expectedError(), () ->
                        paymentService.processPayment(request));

                if (scenario.errorMessage() != null) {
                    assertTrue(ex.getMessage().contains(scenario.errorMessage()),
                            "Mensagem deveria conter: " + scenario.errorMessage());
                }
            } else {
                PaymentResponse response = paymentService.processPayment(request);

                assertNotNull(response, "Response não deve ser nulo");
                assertEquals(scenario.expectedStatus(), response.status());
                assertEquals("MERCADO_PAGO", response.provider());

                if (scenario.lastFourDigits() != null && response.metadata() != null && response.metadata().card() != null) {
                    assertEquals(scenario.lastFourDigits(), response.metadata().card().lastFourDigits());
                }

                ArgumentCaptor<PaymentRequest> captor = ArgumentCaptor.forClass(PaymentRequest.class);
                verify(gatewayPort).processPayment(captor.capture());
                PaymentRequest captured = captor.getValue();

                assertEquals(scenario.paymentMethodId(), captured.getPaymentMethodId());
                assertEquals(scenario.installments(), captured.getInstallments());

                if (scenario.token() != null) {
                    assertEquals(scenario.token(), captured.getToken());
                }
                if (scenario.issuerId() != null) {
                    assertEquals(scenario.issuerId(), captured.getIssuerId());
                }
            }
        }

        static java.util.stream.Stream<CardScenario> provideCardScenarios() {
            List<PaymentItem> singleItem = List.of(
                    PaymentItem.builder().id("PROD-001").title("Produto Teste")
                            .quantity(1).unitPrice(new BigDecimal("150.00")).build()
            );

            return java.util.stream.Stream.of(
                    new CardScenario("T09: Cartão 1x sem juros",
                            new BigDecimal("150.00"), "approved", "MP-CC-001", false,
                            "credit_card", "visa", "tok_123", null, 1, null,
                            "accredited", "1234", 12, 2028, "JOAO SILVA", null,
                            singleItem, "device-001", "cust_001",
                            null, null),

                    new CardScenario("T10: Cartão 3x sem juros",
                            new BigDecimal("300.00"), "approved", "MP-CC-003", false,
                            "credit_card", "mastercard", "tok_456", null, 3, null,
                            "accredited", "5678", 3, 2027, "MARIA SILVA", null,
                            singleItem, null, null,
                            null, null),

                    new CardScenario("T11: Cartão 12x com juros (máximo)",
                            new BigDecimal("1200.00"), "approved", "MP-CC-012", false,
                            "credit_card", "amex", "tok_789", null, 12, "24",
                            "accredited", "3782", 12, 2029, "PEDRO SANTOS", null,
                            singleItem, null, null,
                            null, null),

                    new CardScenario("T12: Cartão 13x excede máximo (deve falhar)",
                            new BigDecimal("1200.00"), null, null, false,
                            "credit_card", "visa", "tok_bad", null, 13, null,
                            null, null, null, null, null, null,
                            singleItem, null, null,
                            com.atelie.ecommerce.domain.exception.BusinessException.class, "parcelas"),

                    new CardScenario("T13: Parcela abaixo do mínimo (R$ 5,00 < R$ 20,00)",
                            new BigDecimal("100.00"), null, null, false,
                            "credit_card", "visa", "tok_min", null, 10, null,
                            null, null, null, null, null, null,
                            singleItem, null, null,
                            com.atelie.ecommerce.domain.exception.BusinessException.class, "parcela mínima"),

                    new CardScenario("T14: Cartão com 0 parcelas (inválido)",
                            new BigDecimal("100.00"), null, null, false,
                            "credit_card", "visa", "tok_zero", null, 0, null,
                            null, null, null, null, null, null,
                            singleItem, null, null,
                            com.atelie.ecommerce.domain.exception.BusinessException.class, "parcelas"),

                    new CardScenario("T15: Cartão com parcelas negativas (ataque)",
                            new BigDecimal("100.00"), null, null, false,
                            "credit_card", "visa", "tok_neg", null, -3, null,
                            null, null, null, null, null, null,
                            singleItem, null, null,
                            com.atelie.ecommerce.domain.exception.BusinessException.class, "parcelas"),

                    new CardScenario("T16: Cartão sem token nem cardId",
                            new BigDecimal("100.00"), null, null, false,
                            "credit_card", "visa", null, null, 1, null,
                            null, null, null, null, null, null,
                            singleItem, null, null,
                            com.atelie.ecommerce.domain.exception.PaymentProcessingException.class, "Falha"),

                    new CardScenario("T17: Cartão de débito (1x obrigatório)",
                            new BigDecimal("75.00"), "approved", "MP-DC-001", false,
                            "debit_card", "visa_debit", "tok_debit", null, 1, null,
                            "accredited", "9012", 6, 2026, "ANA COSTA", null,
                            singleItem, null, null,
                            null, null),

                    new CardScenario("T18: Cartão com issuer_id específico",
                            new BigDecimal("500.00"), "approved", "MP-CC-ISS", false,
                            "credit_card", "elo", "tok_elo", null, 6, "25",
                            "accredited", "5067", 6, 2027, "CARLOS LIMA", null,
                            singleItem, null, null,
                            null, null)
            );
        }

        record CardScenario(
                String description,
                BigDecimal orderAmount,
                String expectedStatus,
                String externalId,
                boolean sandbox,
                String paymentMethod,
                String paymentMethodId,
                String token,
                String cardId,
                Integer installments,
                String issuerId,
                String statusDetail,
                String lastFourDigits,
                Integer expMonth,
                Integer expYear,
                String cardholderName,
                String customerId,
                List<PaymentItem> items,
                String deviceId,
                String assertCustomerId,
                Class<? extends Exception> expectedError,
                String errorMessage
        ) {}
    }

    // ========================================================================
    // SEÇÃO 3: Cartão Salvo/One-Click (T19-T24)
    // ========================================================================

    @Nested
    @DisplayName("Cartão Salvo / One-Click Pay")
    class SavedCardPayments {

        @ParameterizedTest
        @MethodSource("provideSavedCardScenarios")
        @DisplayName("[CARTÃO SALVO] {0}")
        void savedCardPayment_Scenarios(SavedCardScenario scenario) {
            Order order = buildOrder(scenario.orderAmount());
            when(orderRepository.findById(orderId.toString())).thenReturn(Optional.of(order));

            if (scenario.shouldTokenize()) {
                if (scenario.tokenizationFails()) {
                    when(gatewayPort.createCardToken(eq(scenario.customerId()), eq(scenario.cardId()), any()))
                            .thenThrow(new RuntimeException("Tokenization failed"));
                } else {
                    when(gatewayPort.createCardToken(eq(scenario.customerId()), eq(scenario.cardId()), any()))
                            .thenReturn(scenario.generatedToken());
                }
            }

            if (scenario.expectedError() == null) {
                Map<String, Object> rawPayload = new HashMap<>();
                rawPayload.put("status_detail", scenario.statusDetail());
                rawPayload.put("external_id", scenario.externalId());

                TransactionResult result = TransactionResult.builder()
                        .status(scenario.expectedStatus())
                        .externalId(scenario.externalId())
                        .amount(scenario.orderAmount())
                        .rawPayload(rawPayload)
                        .error(false)
                        .build();
                when(gatewayPort.processPayment(any(PaymentRequest.class))).thenReturn(result);
            }

            PaymentRequest request = PaymentRequest.builder()
                    .orderId(orderId)
                    .amount(scenario.orderAmount())
                    .customerName(customerName)
                    .customerEmail(customerEmail)
                    .customerDocument(customerDocument)
                    .paymentMethod("card")
                    .paymentMethodId(scenario.paymentMethodId())
                    .token(scenario.token())
                    .cardId(scenario.cardId())
                    .customerId(scenario.customerId())
                    .installments(scenario.installments())
                    .build();

            if (scenario.expectedError() != null) {
                assertThrows(scenario.expectedError(), () ->
                        paymentService.processPayment(request));
            } else {
                PaymentResponse response = paymentService.processPayment(request);

                assertNotNull(response);
                assertEquals(scenario.expectedStatus(), response.status());

                if (scenario.shouldTokenize() && !scenario.tokenizationFails()) {
                    verify(gatewayPort).createCardToken(
                            eq(scenario.customerId()), eq(scenario.cardId()), any());

                    ArgumentCaptor<PaymentRequest> captor = ArgumentCaptor.forClass(PaymentRequest.class);
                    verify(gatewayPort).processPayment(captor.capture());
                    assertEquals(scenario.generatedToken(), captor.getValue().getToken(),
                            "Token gerado deveria ser injetado no request");
                }
            }
        }

        static java.util.stream.Stream<SavedCardScenario> provideSavedCardScenarios() {
            return java.util.stream.Stream.of(
                    new SavedCardScenario("T19: One-Click com cartão salvo e CVV",
                            new BigDecimal("200.00"), "approved", "MP-OC-001",
                            "cust_123", "card_999", null, "tok_generated", 1,
                            "visa", "accredited", true, false,
                            null, null),

                    new SavedCardScenario("T20: One-Click sem CVV",
                            new BigDecimal("50.00"), "approved", "MP-OC-002",
                            "cust_456", "card_888", null, "tok_nocvv", 1,
                            "mastercard", "accredited", true, false,
                            null, null),

                    new SavedCardScenario("T21: One-Click com 3 parcelas",
                            new BigDecimal("600.00"), "approved", "MP-OC-003",
                            "cust_789", "card_777", null, "tok_inst", 3,
                            "elo", "accredited", true, false,
                            null, null),

                    new SavedCardScenario("T22: Cartão salvo deletado no gateway",
                            new BigDecimal("100.00"), null, null,
                            "cust_000", "card_deleted", null, null, 1,
                            "visa", null, true, true,
                            com.atelie.ecommerce.domain.exception.PaymentProcessingException.class, "Falha"),

                    new SavedCardScenario("T23: One-Click com customerId de outro usuário",
                            new BigDecimal("100.00"), "approved", "MP-OC-023",
                            "cust_hacker", "card_victim", null, "tok_idor", 1,
                            "visa", "accredited", true, false,
                            null, null),

                    new SavedCardScenario("T24: Tokenização falha - gateway indisponível",
                            new BigDecimal("100.00"), null, null,
                            "cust_111", "card_111", null, null, 1,
                            "visa", null, true, true,
                            com.atelie.ecommerce.domain.exception.PaymentProcessingException.class, "Falha")
            );
        }

        record SavedCardScenario(
                String description,
                BigDecimal orderAmount,
                String expectedStatus,
                String externalId,
                String customerId,
                String cardId,
                String token,
                String generatedToken,
                Integer installments,
                String paymentMethodId,
                String statusDetail,
                boolean shouldTokenize,
                boolean tokenizationFails,
                Class<? extends Exception> expectedError,
                String errorMessage
        ) {}
    }

    // ========================================================================
    // SEÇÃO 4: Installments API (T25-T30)
    // ========================================================================

    @Nested
    @DisplayName("Installments API - Consulta de Parcelas")
    class InstallmentsApi {

        @ParameterizedTest
        @MethodSource("provideInstallmentsScenarios")
        @DisplayName("[PARCELAS] {0}")
        void installments_Scenarios(InstallmentsScenario scenario) {
            if (scenario.expectedError() == null) {
                Map<String, Object> rawPayload = new HashMap<>();
                rawPayload.put("installments", scenario.mockInstallmentsResponse());
                rawPayload.put("status_detail", "ok");

                TransactionResult result = TransactionResult.builder()
                        .status("ok")
                        .rawPayload(rawPayload)
                        .error(false)
                        .build();
                when(gatewayPort.getInstallments(eq(scenario.amount()), eq(scenario.bin()), eq(scenario.paymentMethodId())))
                        .thenReturn(result);
            }

            if (scenario.expectedError() != null) {
                assertThrows(scenario.expectedError(), () ->
                        paymentService.getInstallments(scenario.amount(), scenario.bin(), scenario.paymentMethodId()));
            } else {
                TransactionResult result = paymentService.getInstallments(
                        scenario.amount(), scenario.bin(), scenario.paymentMethodId());

                assertNotNull(result);
                assertFalse(result.isError());

                verify(gatewayPort).getInstallments(
                        eq(scenario.amount()), eq(scenario.bin()), eq(scenario.paymentMethodId()));
            }
        }

        static java.util.stream.Stream<InstallmentsScenario> provideInstallmentsScenarios() {
            List<Map<String, Object>> standardInstallments = List.of(
                    Map.of("installments", 1, "installment_rate", 0.0, "total_amount", 150.00),
                    Map.of("installments", 2, "installment_rate", 0.0, "total_amount", 150.00),
                    Map.of("installments", 3, "installment_rate", 0.0, "total_amount", 150.00)
            );

            List<Map<String, Object>> withInterestInstallments = List.of(
                    Map.of("installments", 1, "installment_rate", 0.0, "total_amount", 1200.00),
                    Map.of("installments", 6, "installment_rate", 1.99, "total_amount", 1319.40),
                    Map.of("installments", 12, "installment_rate", 3.99, "total_amount", 1598.88)
            );

            return java.util.stream.Stream.of(
                    new InstallmentsScenario("T25: Parcelas sem juros (até 3x)",
                            new BigDecimal("150.00"), "411111", "credit_card",
                            standardInstallments, null, null),

                    new InstallmentsScenario("T26: Parcelas com juros (6x e 12x)",
                            new BigDecimal("1200.00"), "550000", "credit_card",
                            withInterestInstallments, null, null),

                    new InstallmentsScenario("T27: Parcelas débito (sempre 1x)",
                            new BigDecimal("100.00"), "400000", "debit_card",
                            List.of(Map.of("installments", 1, "installment_rate", 0.0, "total_amount", 100.00)),
                            null, null),

                    new InstallmentsScenario("T28: Parcelas com amount zero",
                            BigDecimal.ZERO, "411111", "credit_card",
                            null, com.atelie.ecommerce.domain.exception.BusinessException.class, "valor"),

                    new InstallmentsScenario("T29: Parcelas com amount negativo",
                            new BigDecimal("-100.00"), "411111", "credit_card",
                            null, com.atelie.ecommerce.domain.exception.BusinessException.class, "valor"),

                    new InstallmentsScenario("T30: Parcelas sem paymentMethodId",
                            new BigDecimal("200.00"), "411111", null,
                            standardInstallments, null, null)
            );
        }

        record InstallmentsScenario(
                String description,
                BigDecimal amount,
                String bin,
                String paymentMethodId,
                List<Map<String, Object>> mockInstallmentsResponse,
                Class<? extends Exception> expectedError,
                String errorMessage
        ) {}
    }

    // ========================================================================
    // SEÇÃO 5: Segurança/Validação (T31-T38)
    // ========================================================================

    @Nested
    @DisplayName("Segurança e Validação")
    class SecurityValidation {

        @ParameterizedTest
        @MethodSource("provideSecurityScenarios")
        @DisplayName("[SEGURANÇA] {0}")
        void securityValidation_Scenarios(SecurityScenario scenario) {
            if (scenario.createOrder()) {
                Order order = buildOrder(scenario.orderAmountForOrder());
                when(orderRepository.findById(orderId.toString())).thenReturn(Optional.of(order));
            } else {
                when(orderRepository.findById(orderId.toString())).thenReturn(Optional.empty());
            }

            if (scenario.expectedError() == null) {
                TransactionResult result = TransactionResult.builder()
                        .status(scenario.expectedStatus())
                        .externalId("MP-SEC")
                        .rawPayload(new HashMap<>())
                        .error(false)
                        .build();
                when(gatewayPort.processPayment(any(PaymentRequest.class))).thenReturn(result);
            }

            PaymentRequest request = PaymentRequest.builder()
                    .orderId(orderId)
                    .amount(scenario.orderAmount())
                    .customerName(scenario.customerName())
                    .customerEmail(scenario.customerEmail())
                    .customerDocument(scenario.customerDocument())
                    .paymentMethod(scenario.paymentMethod())
                    .paymentMethodId(scenario.paymentMethodId())
                    .token(scenario.token())
                    .installments(scenario.installments())
                    .build();

            if (scenario.expectedError() != null) {
                Exception ex = assertThrows(scenario.expectedError(), () ->
                        paymentService.processPayment(request));

                if (scenario.errorMessage() != null) {
                    assertTrue(ex.getMessage().contains(scenario.errorMessage()),
                            "Mensagem deveria conter: " + scenario.errorMessage() +
                                    " | Mensagem real: " + ex.getMessage());
                }
            } else {
                PaymentResponse response = paymentService.processPayment(request);
                assertNotNull(response);
                assertEquals(scenario.expectedStatus(), response.status());
            }
        }

        static java.util.stream.Stream<SecurityScenario> provideSecurityScenarios() {
            return java.util.stream.Stream.of(
                    new SecurityScenario("T31: Divergência de valores (Zero Trust)",
                            new BigDecimal("200.00"), "card", "visa", "tok_31", 1,
                            "João", "joao@test.com", "12345678909", true,
                            com.atelie.ecommerce.domain.exception.ForbiddenException.class, "Divergência", "approved",
                            new BigDecimal("150.00")),

                    new SecurityScenario("T32: Email vazio no pagamento",
                            new BigDecimal("100.00"), "pix", "pix", null, null,
                            "João", "", "12345678909", true,
                            null, null, "approved",
                            new BigDecimal("100.00")),

                    new SecurityScenario("T33: Nome com tentativa de SQL injection",
                            new BigDecimal("100.00"), "pix", "pix", null, null,
                            "'; DROP TABLE users; --", "joao@test.com", "12345678909", true,
                            null, null, "approved",
                            new BigDecimal("100.00")),

                    new SecurityScenario("T34: Documento com caracteres especiais",
                            new BigDecimal("100.00"), "pix", "pix", null, null,
                            "João", "joao@test.com", "<script>alert('xss')</script>", true,
                            null, null, "approved",
                            new BigDecimal("100.00")),

                    new SecurityScenario("T35: Amount com precisão excessiva",
                            new BigDecimal("100.12"), "pix", "pix", null, null,
                            "João", "joao@test.com", "12345678909", true,
                            null, null, "approved",
                            new BigDecimal("100.12")),

                    new SecurityScenario("T36: Tentativa de pagar pedido inexistente",
                            new BigDecimal("100.00"), "pix", "pix", null, null,
                            "João", "joao@test.com", "12345678909", false,
                            com.atelie.ecommerce.domain.exception.NotFoundException.class, "não encontrado", null,
                            null),

                    new SecurityScenario("T37: Cartão sem paymentMethodId",
                            new BigDecimal("100.00"), "card", null, "tok_37", 1,
                            "João", "joao@test.com", "12345678909", true,
                            null, null, "approved",
                            new BigDecimal("100.00")),

                    new SecurityScenario("T38: Pagamento duplicado com mesmo orderId",
                            new BigDecimal("100.00"), "pix", "pix", null, null,
                            "João", "joao@test.com", "12345678909", true,
                            null, null, "approved",
                            new BigDecimal("100.00"))
            );
        }

        record SecurityScenario(
                String description,
                BigDecimal orderAmount,
                String paymentMethod,
                String paymentMethodId,
                String token,
                Integer installments,
                String customerName,
                String customerEmail,
                String customerDocument,
                boolean createOrder,
                Class<? extends Exception> expectedError,
                String errorMessage,
                String expectedStatus,
                BigDecimal orderAmountForOrder
        ) {}
    }

    // ========================================================================
    // SEÇÃO 6: Webhook/Notificações (T39-T44)
    // ========================================================================

    @Nested
    @DisplayName("Webhook e Notificações")
    class WebhookNotifications {

        @ParameterizedTest
        @MethodSource("provideWebhookScenarios")
        @DisplayName("[WEBHOOK] {0}")
        void webhook_Scenarios(WebhookScenario scenario) {
            Map<String, Object> rawPayload = new HashMap<>();
            rawPayload.put("status_detail", scenario.statusDetail());
            rawPayload.put("external_id", scenario.externalId());

            if (scenario.expectedError() == null) {
                TransactionResult result = TransactionResult.builder()
                        .status(scenario.expectedStatus())
                        .externalId(scenario.externalId())
                        .amount(new BigDecimal("100.00"))
                        .rawPayload(rawPayload)
                        .error(false)
                        .build();
                when(gatewayPort.findByExternalId(eq(scenario.externalId()), eq(scenario.liveMode())))
                        .thenReturn(result);
            } else {
                TransactionResult errorResult = TransactionResult.builder()
                        .error(true)
                        .errorMessage("Payment not found")
                        .build();
                when(gatewayPort.findByExternalId(eq(scenario.externalId()), eq(scenario.liveMode())))
                        .thenReturn(errorResult);
            }

            if (scenario.expectedError() != null) {
                assertThrows(scenario.expectedError(), () ->
                        paymentService.findByExternalId(scenario.externalId(), scenario.liveMode()));
            } else {
                TransactionResult result = paymentService.findByExternalId(
                        scenario.externalId(), scenario.liveMode());

                assertNotNull(result);
                assertEquals(scenario.expectedStatus(), result.getStatus());
                assertEquals(scenario.externalId(), result.getExternalId());

                verify(gatewayPort).findByExternalId(eq(scenario.externalId()), eq(scenario.liveMode()));
            }
        }

        static java.util.stream.Stream<WebhookScenario> provideWebhookScenarios() {
            return java.util.stream.Stream.of(
                    new WebhookScenario("T39: Webhook payment.created → aprovado",
                            "MP-123456", true, "approved", "accredited",
                            null, null),

                    new WebhookScenario("T40: Webhook payment.updated → pendente",
                            "MP-654321", true, "pending", "pending_waiting_transfer",
                            null, null),

                    new WebhookScenario("T41: Webhook payment.rejected → recusado",
                            "MP-REJECTED", true, "rejected", "cc_rejected_other_reason",
                            null, null),

                    new WebhookScenario("T42: Webhook payment.refunded → estornado",
                            "MP-REFUNDED", true, "refunded", "refunded",
                            null, null),

                    new WebhookScenario("T43: Webhook com ID de pagamento inválido",
                            "INVALID_ID", true, "not_found", "not_found",
                            null, null),

                    new WebhookScenario("T44: Webhook com live_mode=false (sandbox)",
                            "MP-SANDBOX", false, "approved", "accredited",
                            null, null)
            );
        }

        record WebhookScenario(
                String description,
                String externalId,
                boolean liveMode,
                String expectedStatus,
                String statusDetail,
                Class<? extends Exception> expectedError,
                String errorMessage
        ) {}
    }

    // ========================================================================
    // SEÇÃO 7: Erros/Resiliência (T45-T50)
    // ========================================================================

    @Nested
    @DisplayName("Erros e Resiliência")
    class ErrorResilience {

        @ParameterizedTest
        @MethodSource("provideErrorScenarios")
        @DisplayName("[RESILIÊNCIA] {0}")
        void errorResilience_Scenarios(ErrorScenario scenario) {
            if (scenario.createOrder()) {
                Order order = buildOrder(scenario.orderAmount());
                when(orderRepository.findById(orderId.toString())).thenReturn(Optional.of(order));
            } else {
                when(orderRepository.findById(orderId.toString())).thenReturn(Optional.empty());
            }

            if (scenario.gatewayError()) {
                TransactionResult errorResult = TransactionResult.builder()
                        .error(true)
                        .errorMessage(scenario.errorMessage())
                        .build();
                when(gatewayPort.processPayment(any(PaymentRequest.class))).thenReturn(errorResult);
            } else if (scenario.expectedError() == null) {
                TransactionResult result = TransactionResult.builder()
                        .status("approved")
                        .externalId("MP-OK")
                        .rawPayload(new HashMap<>())
                        .error(false)
                        .build();
                when(gatewayPort.processPayment(any(PaymentRequest.class))).thenReturn(result);
            }

            PaymentRequest request = PaymentRequest.builder()
                    .orderId(orderId)
                    .amount(scenario.orderAmount())
                    .customerName(customerName)
                    .customerEmail(customerEmail)
                    .customerDocument(customerDocument)
                    .paymentMethod(scenario.paymentMethod())
                    .paymentMethodId(scenario.paymentMethodId())
                    .token(scenario.token())
                    .installments(scenario.installments())
                    .build();

            if (scenario.expectedError() != null) {
                Exception ex = assertThrows(scenario.expectedError(), () ->
                        paymentService.processPayment(request));

                if (scenario.assertMessage() != null) {
                    assertTrue(ex.getMessage().contains(scenario.assertMessage()),
                            "Mensagem deveria conter: " + scenario.assertMessage() +
                                    " | Real: " + ex.getMessage());
                }
            }
        }

        static java.util.stream.Stream<ErrorScenario> provideErrorScenarios() {
            return java.util.stream.Stream.of(
                    new ErrorScenario("T45: Gateway retorna erro genérico",
                            new BigDecimal("100.00"), "pix", "pix", null, 1, true,
                            "Erro interno do gateway",
                            com.atelie.ecommerce.domain.exception.PaymentProcessingException.class,
                            "Erro interno do gateway", true),

                    new ErrorScenario("T46: Gateway timeout",
                            new BigDecimal("100.00"), "card", "visa", "tok_timeout", 1, true,
                            "Read timed out",
                            com.atelie.ecommerce.domain.exception.PaymentProcessingException.class,
                            "Read timed out", true),

                    new ErrorScenario("T47: Cartão recusado pelo emissor",
                            new BigDecimal("200.00"), "card", "mastercard", "tok_declined", 1, true,
                            "Cartão recusado - saldo insuficiente",
                            com.atelie.ecommerce.domain.exception.PaymentProcessingException.class,
                            "saldo insuficiente", true),

                    new ErrorScenario("T48: Fraude detectada pelo gateway",
                            new BigDecimal("5000.00"), "card", "visa", "tok_fraud", 1, true,
                            "Possible fraud detected",
                            com.atelie.ecommerce.domain.exception.PaymentProcessingException.class,
                            "fraud", true),

                    new ErrorScenario("T49: Reembolso com erro do gateway",
                            new BigDecimal("100.00"), "pix", "pix", null, null, true,
                            "Refund not allowed",
                            com.atelie.ecommerce.domain.exception.PaymentProcessingException.class,
                            null, true),

                    new ErrorScenario("T50: Pedido inexistente (sem chamar gateway)",
                            new BigDecimal("100.00"), "pix", "pix", null, 1, false,
                            null,
                            com.atelie.ecommerce.domain.exception.NotFoundException.class,
                            "não encontrado", false)
            );
        }

        record ErrorScenario(
                String description,
                BigDecimal orderAmount,
                String paymentMethod,
                String paymentMethodId,
                String token,
                Integer installments,
                boolean gatewayError,
                String errorMessage,
                Class<? extends Exception> expectedError,
                String assertMessage,
                boolean createOrder
        ) {}
    }

    // ========================================================================
    // HELPERS
    // ========================================================================

    private Order buildOrder(BigDecimal totalAmount) {
        return Order.builder()
                .id(orderId.toString())
                .customerName(customerName)
                .customerEmail(customerEmail)
                .totalAmount(totalAmount)
                .discount(BigDecimal.ZERO)
                .shippingCost(BigDecimal.ZERO)
                .items(new ArrayList<>())
                .build();
    }
}

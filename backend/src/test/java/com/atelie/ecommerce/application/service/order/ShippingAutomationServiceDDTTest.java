package com.atelie.ecommerce.application.service.order;

import com.atelie.ecommerce.application.service.config.DynamicConfigService;
import com.atelie.ecommerce.application.service.shipping.MelhorEnvioAuthService;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.model.OrderItem;
import com.atelie.ecommerce.domain.order.model.OrderStatus;
import com.atelie.ecommerce.domain.order.repository.OrderRepository;
import com.atelie.ecommerce.infrastructure.shipping.melhorenvio.MelhorEnvioClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.*;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Testes DDT para ShippingAutomationService
 * Sprint 2 - T19.9
 *
 * Cobertura: CF (Caminho Feliz), BC (Boundary Cases), FE (Falhas Externas)
 */
@ExtendWith(MockitoExtension.class)
class ShippingAutomationServiceDDTTest {

    @Mock
    private MelhorEnvioClient melhorEnvioClient;

    @Mock
    private DynamicConfigService configService;

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private MelhorEnvioAuthService authService;

    @InjectMocks
    private ShippingAutomationService service;

    private UUID orderId;
    private Order mockOrder;

    @BeforeEach
    void setUp() {
        orderId = UUID.randomUUID();
        mockOrder = createMockOrder(orderId, OrderStatus.PAID, "Melhor Envio", "12345");
    }

    @Nested
    @DisplayName("Automação de Frete - Fluxo Principal")
    class ShippingAutomation {

        record AutomationScenario(
                String description,
                OrderStatus orderStatus,
                String shippingProvider,
                String shippingServiceId,
                boolean hasItems,
                boolean automationEnabled,
                boolean tokenValid,
                boolean addToCartSuccess,
                boolean checkoutSuccess,
                boolean printSuccess,
                boolean expectOrderSaved
        ) {}

        static Stream<AutomationScenario> provideScenarios() {
            return Stream.of(
                    // Caminhos Felizes (CF)
                    new AutomationScenario("T01: Pedido pago, Melhor Envio, fluxo completo",
                            OrderStatus.PAID, "Melhor Envio", "12345", true,
                            true, true, true, true, true, true),

                    new AutomationScenario("T02: Pedido já com ID externo (apenas checkout)",
                            OrderStatus.PAID, "Melhor Envio", "12345", true,
                            true, true, false, true, true, true),

                    // Boundary Cases (BC)
                    new AutomationScenario("T03: Pedido não pago - ignora",
                            OrderStatus.PENDING, "Melhor Envio", "12345", true,
                            true, true, false, false, false, false),

                    new AutomationScenario("T04: Outro provedor de frete - ignora",
                            OrderStatus.PAID, "Correios", "12345", true,
                            true, true, false, false, false, false),

                    new AutomationScenario("T05: Sem shippingServiceId - ignora",
                            OrderStatus.PAID, "Melhor Envio", null, true,
                            true, true, false, false, false, false),

                    new AutomationScenario("T06: Sem itens - ignora",
                            OrderStatus.PAID, "Melhor Envio", "12345", false,
                            true, true, false, false, false, false),

                    new AutomationScenario("T07: Automação desativada - ignora",
                            OrderStatus.PAID, "Melhor Envio", "12345", true,
                            false, true, false, false, false, false),

                    // Falhas Externas (FE)
                    new AutomationScenario("T08: Token expirado - ignora gracefully",
                            OrderStatus.PAID, "Melhor Envio", "12345", true,
                            true, false, false, false, false, false),

                    new AutomationScenario("T09: Falha no addToCart - continua",
                            OrderStatus.PAID, "Melhor Envio", "12345", true,
                            true, true, false, false, false, false),

                    new AutomationScenario("T10: Falha no checkout - continua",
                            OrderStatus.PAID, "Melhor Envio", "12345", true,
                            true, true, true, false, false, true),

                    new AutomationScenario("T11: Falha no print - continua",
                            OrderStatus.PAID, "Melhor Envio", "12345", true,
                            true, true, true, true, false, true)
            );
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("provideScenarios")
        @DisplayName("[CF/BC/FE] Cenários de automação de frete")
        void automateShipping_Scenarios(AutomationScenario scenario) {
            // Criar pedido conforme cenário
            Order order = createMockOrder(orderId, scenario.orderStatus(), scenario.shippingProvider(), scenario.shippingServiceId());
            if (!scenario.hasItems()) {
                order.setItems(Collections.emptyList());
            }

            // Configurar mocks
            if (scenario.orderStatus() == OrderStatus.PAID &&
                    "Melhor Envio".equalsIgnoreCase(scenario.shippingProvider()) &&
                    scenario.shippingServiceId() != null &&
                    scenario.hasItems()) {

                when(configService.getBoolean("MELHOR_ENVIO_AUTOMATION_ENABLED", false))
                        .thenReturn(scenario.automationEnabled());

                if (scenario.automationEnabled()) {
                    if (scenario.tokenValid()) {
                        when(authService.getValidToken("Melhor Envio")).thenReturn("valid_token");
                        when(authService.getBaseUrl("Melhor Envio")).thenReturn("https://api.melhorenvio.com");

                        // Mock addToCart
                        if (order.getShippingIdExternal() == null && scenario.addToCartSuccess()) {
                            Map<String, Object> cartResponse = Map.of("id", "external_123");
                            when(melhorEnvioClient.addToCart(anyString(), anyString(), anyMap()))
                                    .thenReturn(cartResponse);
                        }

                        // Mock config seller
                        when(configService.getMap(eq("MELHOR_ENVIO_SELLER"), anyMap()))
                                .thenReturn(Map.of(
                                        "name", "Ateliê Filhos de Aruanda",
                                        "email", "contato@ateliefilhosdearuanda.com.br",
                                        "cep", "01001-000"
                                ));

                        // Mock checkout
                        if (scenario.addToCartSuccess() || order.getShippingIdExternal() != null) {
                            if (scenario.checkoutSuccess()) {
                                doNothing().when(melhorEnvioClient).checkout(anyString(), anyString(), anyMap());

                                // Mock print
                                if (scenario.printSuccess()) {
                                    Map<String, Object> printResponse = Map.of("url", "https://melhorenvio.com/label/123.pdf");
                                    when(melhorEnvioClient.generatePrint(anyString(), anyString(), anyMap()))
                                            .thenReturn(printResponse);
                                } else {
                                    when(melhorEnvioClient.generatePrint(anyString(), anyString(), anyMap()))
                                            .thenReturn(Collections.emptyMap());
                                }
                            } else {
                                doThrow(new RuntimeException("Checkout failed"))
                                        .when(melhorEnvioClient).checkout(anyString(), anyString(), anyMap());
                            }
                        }

                        // Mock document retention
                        when(configService.getLong("DOCUMENT_RETENTION_DAYS", 30L))
                                .thenReturn(30L);

                        if (scenario.expectOrderSaved()) {
                            when(orderRepository.save(any(Order.class))).thenReturn(order);
                        }
                    } else {
                        when(authService.getValidToken("Melhor Envio"))
                                .thenThrow(new RuntimeException("Token expired"));
                    }
                }
            }

            // Executar
            assertDoesNotThrow(() -> service.automateShipping(order));

            // Verificações
            if (scenario.expectOrderSaved()) {
                verify(orderRepository).save(any(Order.class));
            } else {
                verify(orderRepository, never()).save(any(Order.class));
            }
        }
    }

    @Nested
    @DisplayName("Validação de Dados do Payload")
    class PayloadValidation {

        @ParameterizedTest(name = "T12: {0}")
        @MethodSource("providePayloadScenarios")
        @DisplayName("[CF] Validação de estrutura do payload")
        void payloadValidation_Scenarios(String description, Order order,
                                         boolean expectPayloadWithFromTo) {
            when(configService.getBoolean("MELHOR_ENVIO_AUTOMATION_ENABLED", false))
                    .thenReturn(true);
            when(authService.getValidToken("Melhor Envio")).thenReturn("token");
            when(authService.getBaseUrl("Melhor Envio")).thenReturn("https://api.melhorenvio.com");
            when(configService.getMap(eq("MELHOR_ENVIO_SELLER"), anyMap()))
                    .thenReturn(Map.of("name", "Ateliê", "email", "a@a.com", "cep", "01001-000"));
            when(configService.getLong("DOCUMENT_RETENTION_DAYS", 30L)).thenReturn(30L);

            Map<String, Object> cartResponse = Map.of("id", "ext_123");
            when(melhorEnvioClient.addToCart(anyString(), anyString(), anyMap()))
                    .thenReturn(cartResponse);
            doNothing().when(melhorEnvioClient).checkout(anyString(), anyString(), anyMap());
            when(melhorEnvioClient.generatePrint(anyString(), anyString(), anyMap()))
                    .thenReturn(Map.of("url", "https://label.pdf"));

            when(orderRepository.save(any())).thenReturn(order);

            service.automateShipping(order);

            verify(melhorEnvioClient).addToCart(anyString(), anyString(),
                    argThat(payload -> {
                        if (!expectPayloadWithFromTo) return true;
                        return payload.containsKey("from") &&
                                payload.containsKey("to") &&
                                payload.containsKey("products") &&
                                payload.containsKey("volumes") &&
                                payload.containsKey("service");
                    }));
        }

        static Stream<org.junit.jupiter.params.provider.Arguments> providePayloadScenarios() {
            return Stream.of(
                    org.junit.jupiter.params.provider.Arguments.of(
                            "Payload com dados completos",
                            createMockOrder(UUID.randomUUID(), OrderStatus.PAID, "Melhor Envio", "12345"),
                            true),

                    org.junit.jupiter.params.provider.Arguments.of(
                            "Payload com cliente sem documento",
                            createMockOrderWithoutDocument(UUID.randomUUID()),
                            true),

                    org.junit.jupiter.params.provider.Arguments.of(
                            "Payload com múltiplos produtos",
                            createMockOrderWithMultipleItems(UUID.randomUUID()),
                            true)
            );
        }
    }

    @Nested
    @DisplayName("Token Expirado e Refresh")
    class TokenRefresh {

        @ParameterizedTest(name = "T13: {0}")
        @MethodSource("provideTokenScenarios")
        @DisplayName("[FE] Cenários de token e refresh")
        void tokenScenarios(String description, boolean tokenValid,
                            Exception tokenException) {
            Order order = createMockOrder(UUID.randomUUID(), OrderStatus.PAID, "Melhor Envio", "12345");

            when(configService.getBoolean("MELHOR_ENVIO_AUTOMATION_ENABLED", false))
                    .thenReturn(true);

            if (tokenValid) {
                when(authService.getValidToken("Melhor Envio")).thenReturn("valid_token");
                when(authService.getBaseUrl("Melhor Envio")).thenReturn("https://api.melhorenvio.com");
                when(configService.getMap(eq("MELHOR_ENVIO_SELLER"), anyMap()))
                        .thenReturn(Map.of("name", "Ateliê", "email", "a@a.com", "cep", "01001-000"));
                when(melhorEnvioClient.addToCart(any(), any(), any())).thenReturn(Map.of("id", "123"));
                doNothing().when(melhorEnvioClient).checkout(any(), any(), any());
                when(melhorEnvioClient.generatePrint(any(), any(), any())).thenReturn(Map.of("url", "pdf"));
                when(configService.getLong("DOCUMENT_RETENTION_DAYS", 30L)).thenReturn(30L);
                when(orderRepository.save(any())).thenReturn(order);
            } else {
                when(authService.getValidToken("Melhor Envio")).thenThrow(tokenException);
            }

            // Não deve lançar exceção mesmo com erro de token
            assertDoesNotThrow(() -> service.automateShipping(order));
        }

        static Stream<org.junit.jupiter.params.provider.Arguments> provideTokenScenarios() {
            return Stream.of(
                    org.junit.jupiter.params.provider.Arguments.of(
                            "Token válido - sucesso", true, null),

                    org.junit.jupiter.params.provider.Arguments.of(
                            "Token expirado - graceful", false,
                            new RuntimeException("Token expired")),

                    org.junit.jupiter.params.provider.Arguments.of(
                            "Erro de autenticação - graceful", false,
                            new RuntimeException("Auth failed"))
            );
        }
    }

    @Nested
    @DisplayName("Edge Cases e Resiliência")
    class EdgeCasesResilience {

        @ParameterizedTest(name = "T14: {0}")
        @MethodSource("provideEdgeScenarios")
        @DisplayName("[BC/FE] Cenários edge e resiliência")
        void edgeCases(String description, Order order,
                       boolean expectNoException) {
            // Não configura mocks para testar comportamento com dados incompletos
            assertDoesNotThrow(() -> service.automateShipping(order));
        }

        static Stream<org.junit.jupiter.params.provider.Arguments> provideEdgeScenarios() {
            return Stream.of(
                    org.junit.jupiter.params.provider.Arguments.of(
                            "Pedido com dados mínimos",
                            createMinimalOrder(UUID.randomUUID()),
                            true),

                    org.junit.jupiter.params.provider.Arguments.of(
                            "Pedido com endereço incompleto",
                            createIncompleteAddressOrder(UUID.randomUUID()),
                            true),

                    org.junit.jupiter.params.provider.Arguments.of(
                            "Pedido com itens de preço zero",
                            createOrderWithZeroPrice(UUID.randomUUID()),
                            true)
            );
        }
    }

    // Helper methods
    private static Order createMockOrder(UUID id, OrderStatus status, String provider, String serviceId) {
        Order order = new Order();
        order.setId(id.toString());
        order.setStatus(status);
        order.setShippingProvider(provider);
        order.setShippingServiceId(serviceId);
        order.setCustomerName("Cliente Teste");
        order.setCustomerEmail("cliente@teste.com");
        order.setCustomerDocument("12345678900");
        order.setShippingStreet("Rua Teste");
        order.setShippingNumber("123");
        order.setShippingNeighborhood("Centro");
        order.setShippingCity("São Paulo");
        order.setShippingState("SP");
        order.setShippingZipCode("01001-000");

        OrderItem item = new OrderItem();
        item.setProductName("Produto Teste");
        item.setQuantity(1);
        item.setPrice(new BigDecimal("100.00"));
        order.setItems(List.of(item));

        return order;
    }

    private static Order createMockOrderWithoutDocument(UUID id) {
        Order order = createMockOrder(id, OrderStatus.PAID, "Melhor Envio", "12345");
        order.setCustomerDocument(null);
        return order;
    }

    private static Order createMockOrderWithMultipleItems(UUID id) {
        Order order = createMockOrder(id, OrderStatus.PAID, "Melhor Envio", "12345");
        OrderItem item1 = new OrderItem();
        item1.setProductName("Produto A");
        item1.setQuantity(2);
        item1.setPrice(new BigDecimal("50.00"));

        OrderItem item2 = new OrderItem();
        item2.setProductName("Produto B");
        item2.setQuantity(1);
        item2.setPrice(new BigDecimal("75.00"));

        order.setItems(List.of(item1, item2));
        return order;
    }

    private static Order createMinimalOrder(UUID id) {
        Order order = new Order();
        order.setId(id.toString());
        order.setStatus(OrderStatus.PAID);
        order.setShippingProvider("Melhor Envio");
        order.setShippingServiceId("1");
        order.setCustomerName("A");
        order.setCustomerEmail("a@a.com");
        order.setShippingStreet("Rua");
        order.setShippingNumber("1");
        order.setShippingNeighborhood("B");
        order.setShippingCity("C");
        order.setShippingState("SP");
        order.setShippingZipCode("01000-000");

        OrderItem item = new OrderItem();
        item.setProductName("P");
        item.setQuantity(1);
        item.setPrice(BigDecimal.ONE);
        order.setItems(List.of(item));

        return order;
    }

    private static Order createIncompleteAddressOrder(UUID id) {
        Order order = createMockOrder(id, OrderStatus.PAID, "Melhor Envio", "12345");
        order.setShippingNumber(null);
        order.setShippingNeighborhood(null);
        return order;
    }

    private static Order createOrderWithZeroPrice(UUID id) {
        Order order = createMockOrder(id, OrderStatus.PAID, "Melhor Envio", "12345");
        OrderItem item = new OrderItem();
        item.setProductName("Brinde");
        item.setQuantity(1);
        item.setPrice(BigDecimal.ZERO);
        order.setItems(List.of(item));
        return order;
    }
}

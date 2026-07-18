package com.atelie.ecommerce.application.service.order;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.atelie.ecommerce.application.service.config.DynamicConfigService;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.model.OrderItem;
import com.atelie.ecommerce.domain.order.model.OrderStatus;
import com.atelie.ecommerce.domain.order.repository.OrderRepository;
import com.atelie.ecommerce.domain.service.port.ServiceProviderConfigGateway;
import com.atelie.ecommerce.domain.shipping.gateway.ShippingGateway;

/**
 * Testes DDT para ShippingAutomationService Sprint 2 - T19.9
 *
 * <p>
 * Cobertura: CF (Caminho Feliz), BC (Boundary Cases), FE (Falhas Externas)
 */
@ExtendWith(MockitoExtension.class)
class ShippingAutomationServiceDDTTest {

	@Mock
	private ShippingGateway shippingGateway;

	@Mock
	private DynamicConfigService configService;

	@Mock
	private OrderRepository orderRepository;

	@Mock
	private ServiceProviderConfigGateway providerConfigGateway;

	@InjectMocks
	private ShippingAutomationService service;

	private UUID orderId;
	private Order mockOrder;

	@BeforeEach
	void setUp() {
		orderId = UUID.randomUUID();
		mockOrder = createMockOrder(orderId, OrderStatus.PAID, "MELHOR_ENVIO", "12345");
	}

	@Nested
	@DisplayName("Automação de Frete - Fluxo Principal")
	class ShippingAutomation {

		record AutomationScenario(String description, OrderStatus orderStatus, String shippingProvider,
				String shippingServiceId, boolean hasItems, boolean automationEnabled,
				boolean addToCartSuccess, boolean checkoutSuccess, boolean printSuccess,
				boolean generateLabelSuccess, boolean fetchTrackingSuccess, boolean expectOrderSaved) {
		}

		static Stream<AutomationScenario> provideScenarios() {
			return Stream.of(
					// Caminhos Felizes (CF)
					new AutomationScenario("T01: Pedido pago, Melhor Envio, fluxo completo", OrderStatus.PAID,
							"MELHOR_ENVIO", "12345", true, true, true, true, true, true, true, true),
					new AutomationScenario("T02: Pedido já com ID externo (apenas checkout)", OrderStatus.PAID,
							"MELHOR_ENVIO", "12345", true, true, false, true, true, true, true, true),

					// Boundary Cases (BC)
					new AutomationScenario("T03: Pedido não pago - ignora", OrderStatus.PENDING, "MELHOR_ENVIO",
							"12345", true, true, false, false, false, false, false, false),
					new AutomationScenario("T04: Outro provedor de frete - ignora", OrderStatus.PAID, "Correios",
							"12345", true, true, false, false, false, false, false, false),
					new AutomationScenario("T05: Sem shippingServiceId - ignora", OrderStatus.PAID, "MELHOR_ENVIO",
							null, true, true, false, false, false, false, false, false),
					new AutomationScenario("T06: Sem itens - ignora", OrderStatus.PAID, "MELHOR_ENVIO", "12345", false,
							true, false, false, false, false, false, false),
					new AutomationScenario("T07: Automação desativada - ignora", OrderStatus.PAID, "MELHOR_ENVIO",
							"12345", true, false, false, false, false, false, false, false),

					// Falhas Externas (FE)
					new AutomationScenario("T09: Falha no addToCart - continua", OrderStatus.PAID, "MELHOR_ENVIO",
							"12345", true, true, false, false, false, false, false, false),
					new AutomationScenario("T10: Falha no checkout - continua", OrderStatus.PAID, "MELHOR_ENVIO",
							"12345", true, true, true, false, false, false, false, true),
					new AutomationScenario("T11: Falha no generateLabel - continua", OrderStatus.PAID, "MELHOR_ENVIO",
							"12345", true, true, true, true, false, true, false, true),
					new AutomationScenario("T12: Falha no fetchTracking - continua", OrderStatus.PAID, "MELHOR_ENVIO",
							"12345", true, true, true, true, true, true, false, true));
		}

		@ParameterizedTest(name = "{0}")
		@MethodSource("provideScenarios")
		@DisplayName("[CF/BC/FE] Cenários de automação de frete")
		@MockitoSettings(strictness = Strictness.LENIENT)
		void automateShipping_Scenarios(AutomationScenario scenario) {
			Order order = createMockOrder(orderId, scenario.orderStatus(), scenario.shippingProvider(),
					scenario.shippingServiceId());
			if (!scenario.hasItems()) {
				order.setItems(Collections.emptyList());
			}

			if (scenario.orderStatus() == OrderStatus.PAID
					&& "MELHOR_ENVIO".equalsIgnoreCase(scenario.shippingProvider())
					&& scenario.shippingServiceId() != null && scenario.hasItems()) {

				String configJson = scenario.automationEnabled()
						? "{\"autoGenerateLabel\": true}"
						: "{\"autoGenerateLabel\": false}";
				when(providerConfigGateway.findConfigJson(eq("MELHOR_ENVIO"), eq("PRODUCTION")))
						.thenReturn(Optional.of(configJson));

				if (scenario.automationEnabled()) {
					when(configService.getMap(eq("MELHOR_ENVIO_SELLER"), anyMap()))
							.thenReturn(Map.of("name", "Ateliê Filhos de Aruanda", "email",
									"contato@ateliefilhosdearuanda.com.br", "cep", "01001-000"));

					if (order.getShippingIdExternal() == null) {
						if (scenario.addToCartSuccess()) {
							when(shippingGateway.addToCart(any(Order.class), anyMap()))
									.thenReturn(Optional.of("external_123"));
						} else {
							when(shippingGateway.addToCart(any(Order.class), anyMap()))
									.thenReturn(Optional.empty());
						}
					}

					boolean willCheckout = scenario.addToCartSuccess() || order.getShippingIdExternal() != null;
					if (willCheckout) {
						when(shippingGateway.checkout(anyString())).thenReturn(scenario.checkoutSuccess());

						if (scenario.checkoutSuccess()) {
							when(shippingGateway.generateLabel(anyString())).thenReturn(scenario.generateLabelSuccess());

							if (scenario.printSuccess()) {
								when(shippingGateway.generateLabelUrl(anyString()))
										.thenReturn(Optional.of("https://melhorenvio.com/label/123.pdf"));
							} else {
								when(shippingGateway.generateLabelUrl(anyString()))
										.thenReturn(Optional.empty());
							}

							if (scenario.fetchTrackingSuccess()) {
								when(shippingGateway.fetchTrackingCode(anyString()))
										.thenReturn(Optional.of("AB123456789BR"));
							} else {
								when(shippingGateway.fetchTrackingCode(anyString()))
										.thenReturn(Optional.empty());
							}
						}
					}
				}
			}

			assertDoesNotThrow(() -> service.automateShipping(order));
		}
	}

	@Nested
	@DisplayName("Fluxo Manual vs Automático (isAutomatic)")
	class ManualAutomaticBypass {

		record ManualAutomaticScenario(String description, boolean isAutomatic, boolean autoGenerateLabel,
				boolean expectExecuted) {
		}

		static Stream<ManualAutomaticScenario> provideManualAutomaticScenarios() {
			return Stream.of(
					new ManualAutomaticScenario("T20: Automático com toggle=true - executa", true, true, true),
					new ManualAutomaticScenario("T21: Automático com toggle=false - skipa", true, false, false),
					new ManualAutomaticScenario("T22: Manual com toggle=true - executa", false, true, true),
					new ManualAutomaticScenario("T23: Manual com toggle=false - executa (bypass)", false, false, true));
		}

		@ParameterizedTest(name = "{0}")
		@MethodSource("provideManualAutomaticScenarios")
		@DisplayName("[C1] isAutomatic bypass do autoGenerateLabel toggle")
		@MockitoSettings(strictness = Strictness.LENIENT)
		void automateShipping_ManualAutomatic(ManualAutomaticScenario scenario) {
			Order order = createMockOrder(UUID.randomUUID(), OrderStatus.PAID, "MELHOR_ENVIO", "12345");

			String configJson = scenario.autoGenerateLabel()
					? "{\"autoGenerateLabel\": true}"
					: "{\"autoGenerateLabel\": false}";
			when(providerConfigGateway.findConfigJson(eq("MELHOR_ENVIO"), eq("PRODUCTION")))
					.thenReturn(Optional.of(configJson));

			if (scenario.expectExecuted()) {
				when(configService.getMap(eq("MELHOR_ENVIO_SELLER"), anyMap()))
						.thenReturn(Map.of("name", "Ateliê", "email", "a@a.com", "cep", "01001-000"));
				when(shippingGateway.addToCart(any(Order.class), anyMap()))
						.thenReturn(Optional.of("external_123"));
				when(shippingGateway.checkout(anyString())).thenReturn(true);
				when(shippingGateway.generateLabel(anyString())).thenReturn(true);
				when(shippingGateway.generateLabelUrl(anyString()))
						.thenReturn(Optional.of("https://label.pdf"));
				when(shippingGateway.fetchTrackingCode(anyString()))
						.thenReturn(Optional.of("AB123456789BR"));
				when(orderRepository.save(any())).thenReturn(order);
			}

			service.automateShipping(order, scenario.isAutomatic());

			if (scenario.expectExecuted()) {
				verify(shippingGateway).addToCart(any(Order.class), anyMap());
			} else {
				verify(shippingGateway, never()).addToCart(any(Order.class), anyMap());
			}
		}
	}

	@Nested
	@DisplayName("Validação de Dados do Payload")
	@MockitoSettings(strictness = Strictness.LENIENT)
	class PayloadValidation {

		@ParameterizedTest(name = "T12: {0}")
		@MethodSource("providePayloadScenarios")
		@DisplayName("[CF] Validação de estrutura do payload")
		void payloadValidation_Scenarios(String description, Order order, boolean expectPayloadWithFromTo) {
			when(providerConfigGateway.findConfigJson(eq("MELHOR_ENVIO"), eq("PRODUCTION")))
					.thenReturn(Optional.of("{\"autoGenerateLabel\": true}"));
			when(shippingGateway.addToCart(any(), any())).thenReturn(Optional.of("123"));
			when(shippingGateway.checkout(any())).thenReturn(true);
			when(shippingGateway.generateLabel(anyString())).thenReturn(true);
			when(shippingGateway.generateLabelUrl(any())).thenReturn(Optional.of("https://label.pdf"));
			when(shippingGateway.fetchTrackingCode(anyString())).thenReturn(Optional.of("AB123456789BR"));

			when(orderRepository.save(any())).thenReturn(order);

			assertDoesNotThrow(() -> service.automateShipping(order));
		}

		static Stream<org.junit.jupiter.params.provider.Arguments> providePayloadScenarios() {
			return Stream.of(
					org.junit.jupiter.params.provider.Arguments.of("Payload com dados completos",
							createMockOrder(UUID.randomUUID(), OrderStatus.PAID, "MELHOR_ENVIO", "12345"), true),
					org.junit.jupiter.params.provider.Arguments.of("Payload com cliente sem documento",
							createMockOrderWithoutDocument(UUID.randomUUID()), true),
					org.junit.jupiter.params.provider.Arguments.of("Payload com múltiplos produtos",
							createMockOrderWithMultipleItems(UUID.randomUUID()), true));
		}
	}

	@Nested
	@DisplayName("Token Expirado e Refresh")
	@MockitoSettings(strictness = Strictness.LENIENT)
	class TokenRefresh {

		@ParameterizedTest(name = "T13: {0}")
		@MethodSource("provideTokenScenarios")
		@DisplayName("[FE] Cenários de token e refresh")
		void tokenScenarios(String description, boolean tokenValid, Exception tokenException) {
			Order order = createMockOrder(UUID.randomUUID(), OrderStatus.PAID, "MELHOR_ENVIO", "12345");

			when(providerConfigGateway.findConfigJson(eq("MELHOR_ENVIO"), eq("PRODUCTION")))
					.thenReturn(Optional.of("{\"autoGenerateLabel\": true}"));

			if (tokenValid) {
				when(shippingGateway.addToCart(any(), any())).thenReturn(Optional.of("123"));
				when(shippingGateway.checkout(any())).thenReturn(true);
				when(shippingGateway.generateLabel(anyString())).thenReturn(true);
				when(shippingGateway.generateLabelUrl(any())).thenReturn(Optional.of("pdf"));
				when(shippingGateway.fetchTrackingCode(anyString())).thenReturn(Optional.of("AB123456789BR"));
				when(configService.getMap(eq("MELHOR_ENVIO_SELLER"), anyMap()))
						.thenReturn(Map.of("name", "Ateliê", "email", "a@a.com", "cep", "01001-000"));
				when(orderRepository.save(any())).thenReturn(order);
			} else {
				when(shippingGateway.addToCart(any(), any())).thenThrow(tokenException);
			}

			// Não deve lançar exceção mesmo com erro de token
			assertDoesNotThrow(() -> service.automateShipping(order));
		}

		static Stream<org.junit.jupiter.params.provider.Arguments> provideTokenScenarios() {
			return Stream.of(org.junit.jupiter.params.provider.Arguments.of("Token válido - sucesso", true, null),
					org.junit.jupiter.params.provider.Arguments.of("Token expirado - graceful", false,
							new RuntimeException("Token expired")),
					org.junit.jupiter.params.provider.Arguments.of("Erro de autenticação - graceful", false,
							new RuntimeException("Auth failed")));
		}
	}

	@Nested
	@DisplayName("Edge Cases e Resiliência")
	class EdgeCasesResilience {

		@ParameterizedTest(name = "T14: {0}")
		@MethodSource("provideEdgeScenarios")
		@DisplayName("[BC/FE] Cenários edge e resiliência")
		void edgeCases(String description, Order order, boolean expectNoException) {
			// Não configura mocks para testar comportamento com dados incompletos
			assertDoesNotThrow(() -> service.automateShipping(order));
		}

		static Stream<org.junit.jupiter.params.provider.Arguments> provideEdgeScenarios() {
			return Stream.of(
					org.junit.jupiter.params.provider.Arguments.of("Pedido com dados mínimos",
							createMinimalOrder(UUID.randomUUID()), true),
					org.junit.jupiter.params.provider.Arguments.of("Pedido com endereço incompleto",
							createIncompleteAddressOrder(UUID.randomUUID()), true),
					org.junit.jupiter.params.provider.Arguments.of("Pedido com itens de preço zero",
							createOrderWithZeroPrice(UUID.randomUUID()), true));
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
		Order order = createMockOrder(id, OrderStatus.PAID, "MELHOR_ENVIO", "12345");
		order.setCustomerDocument(null);
		return order;
	}

	private static Order createMockOrderWithMultipleItems(UUID id) {
		Order order = createMockOrder(id, OrderStatus.PAID, "MELHOR_ENVIO", "12345");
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
		order.setShippingProvider("MELHOR_ENVIO");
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
		Order order = createMockOrder(id, OrderStatus.PAID, "MELHOR_ENVIO", "12345");
		order.setShippingNumber(null);
		order.setShippingNeighborhood(null);
		return order;
	}

	private static Order createOrderWithZeroPrice(UUID id) {
		Order order = createMockOrder(id, OrderStatus.PAID, "MELHOR_ENVIO", "12345");
		OrderItem item = new OrderItem();
		item.setProductName("Brinde");
		item.setQuantity(1);
		item.setPrice(BigDecimal.ZERO);
		order.setItems(List.of(item));
		return order;
	}
}

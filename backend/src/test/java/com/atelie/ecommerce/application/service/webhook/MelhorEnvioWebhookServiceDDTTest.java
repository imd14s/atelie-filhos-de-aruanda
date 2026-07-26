package com.atelie.ecommerce.application.service.webhook;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.Optional;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.model.OrderStatus;
import com.atelie.ecommerce.domain.order.repository.OrderRepository;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("DDT: Melhor Envio Webhook Service")
class MelhorEnvioWebhookServiceDDTTest {

    @Mock
    private OrderRepository orderRepository;

    private MelhorEnvioWebhookService service;

    @BeforeEach
    void setUp() {
        service = new MelhorEnvioWebhookService(orderRepository);
    }

    @Nested
    @DisplayName("1. Event Types")
    class EventTypes {

        record EventScenario(String description, String event, String tracking, String status,
                OrderStatus expectedOrderStatus, boolean expectTrackingUpdate) {
        }

        static Stream<EventScenario> provideEventScenarios() {
            return Stream.of(
                    new EventScenario("T01: [CF] order.delivered com tracking — status DELIVERED",
                            "order.delivered", "ME001", null, OrderStatus.DELIVERED, true),
                    new EventScenario("T02: [CF] order.posted com tracking — status SHIPPED",
                            "order.posted", "ME002", null, OrderStatus.SHIPPED, true),
                    new EventScenario("T03: [CF] order.posted sem tracking — status SHIPPED",
                            "order.posted", null, null, OrderStatus.SHIPPED, false),
                    new EventScenario("T04: [CF] order.cancelled — status CANCELED",
                            "order.cancelled", "ME004", null, OrderStatus.CANCELED, false),
                    new EventScenario("T05: [BC] order.delivered sem tracking — status DELIVERED",
                            "order.delivered", null, null, OrderStatus.DELIVERED, false),
                    new EventScenario("T06: [CF] order.generated com tracking — tracking salvo",
                            "order.generated", "ME006", null, null, true),
                    new EventScenario("T07: [BC] order.generated sem tracking — sem side effect",
                            "order.generated", null, null, null, false),
                    new EventScenario("T08: [CF] order.cancelled sem tracking — status CANCELED",
                            "order.cancelled", null, null, OrderStatus.CANCELED, false),
                    new EventScenario("T09: [BC] evento desconhecido — ignora",
                            "unknown_event", null, null, null, false));
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("provideEventScenarios")
        @DisplayName("[W1/W2/W3] Processamento de eventos")
        void processEvent_Scenarios(EventScenario scenario) {
            String dataId = "external-123";
            Order order = mock(Order.class);
            when(order.getId()).thenReturn("order-" + dataId);
            when(orderRepository.findByShippingIdExternal(dataId)).thenReturn(Optional.of(order));

            service.processEvent(scenario.event, dataId, scenario.tracking, scenario.status);

            if (scenario.expectTrackingUpdate) {
                verify(order).setTrackingCode(scenario.tracking);
            } else {
                verify(order, never()).setTrackingCode(anyString());
            }

            if (scenario.expectedOrderStatus != null) {
                verify(order).setStatus(scenario.expectedOrderStatus);
            }

            verify(orderRepository).save(order);
        }
    }

    @Nested
    @DisplayName("2. Order Lookup")
    class OrderLookup {

        @ParameterizedTest(name = "{0}")
        @MethodSource("provideLookupScenarios")
        @DisplayName("[W1] Busca de pedido por diferentes estratégias")
        void processEvent_LookupStrategies(LookupScenario scenario) {
            when(orderRepository.findByShippingIdExternal(scenario.dataId))
                    .thenReturn(scenario.foundByExternalId ? Optional.of(scenario.order) : Optional.empty());
            when(orderRepository.findByTrackingCode(scenario.dataId))
                    .thenReturn(scenario.foundByTracking ? Optional.of(scenario.order) : Optional.empty());

            service.processEvent("order.delivered", scenario.dataId, "ME001", null);

            if (scenario.expectProcessed) {
                verify(orderRepository).save(scenario.order);
            } else {
                verify(orderRepository, never()).save(any());
            }
        }

        static Stream<LookupScenario> provideLookupScenarios() {
            Order order = mock(Order.class);
            when(order.getId()).thenReturn("order-lookup");

            return Stream.of(
                    new LookupScenario("T20: [CF] Encontrado por shippingIdExternal", "ext-001",
                            true, false, order, true),
                    new LookupScenario("T21: [CF] Encontrado por tracking code", "track-002",
                            false, true, order, true),
                    new LookupScenario("T22: [BC] Não encontrado — ignora", "not-found-003",
                            false, false, order, false));
        }

        record LookupScenario(String description, String dataId, boolean foundByExternalId,
                boolean foundByTracking, Order order, boolean expectProcessed) {
            @Override
            public String toString() {
                return description;
            }
        }
    }
}

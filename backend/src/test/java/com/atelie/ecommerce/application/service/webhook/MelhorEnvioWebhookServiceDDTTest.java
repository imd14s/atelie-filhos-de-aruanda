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
                    new EventScenario("T01: [CF] tracking_updated delivered — status DELIVERED",
                            "tracking_updated", "ME001", "delivered", OrderStatus.DELIVERED, true),
                    new EventScenario("T02: [CF] tracking_updated in_transit — status SHIPPED",
                            "tracking_updated", "ME002", "in_transit", OrderStatus.SHIPPED, true),
                    new EventScenario("T03: [CF] tracking_updated posted — status SHIPPED",
                            "tracking_updated", "ME003", "posted", OrderStatus.SHIPPED, true),
                    new EventScenario("T04: [CF] tracking_updated canceled — status CANCELED",
                            "tracking_updated", "ME004", "canceled", OrderStatus.CANCELED, true),
                    new EventScenario("T05: [BC] tracking_updated sem tracking — sem update",
                            "tracking_updated", null, "delivered", OrderStatus.DELIVERED, false),
                    new EventScenario("T06: [CF] label_generated com tracking — tracking salvo",
                            "label_generated", "ME006", null, null, true),
                    new EventScenario("T07: [BC] label_generated sem tracking — sem side effect",
                            "label_generated", null, null, null, false),
                    new EventScenario("T08: [CF] label_canceled — sem alteração de status",
                            "label_canceled", null, null, null, false),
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

            service.processEvent("tracking_updated", scenario.dataId, "ME001", "delivered");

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

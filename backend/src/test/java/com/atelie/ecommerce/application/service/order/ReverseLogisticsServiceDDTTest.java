package com.atelie.ecommerce.application.service.order;

import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.repository.OrderRepository;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.infrastructure.serviceengine.ServiceOrchestrator;
import com.atelie.ecommerce.infrastructure.serviceengine.ServiceResult;
import com.atelie.ecommerce.application.service.config.DynamicConfigService;
import com.atelie.ecommerce.application.dto.order.OrderReverseLabelResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.*;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ReverseLogisticsServiceDDTTest {

    @Mock
    private ServiceOrchestrator orchestrator;
    @Mock
    private OrderRepository orderRepository;
    @Mock
    private DynamicConfigService configService;
    
    @InjectMocks
    private ReverseLogisticsService service;

    record ReverseScenario(
        String description,
        UUID orderId,
        Integer serviceId,
        boolean orderFound,
        boolean externalSuccess,
        String errorMessage,
        Class<? extends Exception> expectedErrorType
    ) {}

    @Nested
    @DisplayName("Logística Reversa - DDT")
    class ReverseBatch {

        @ParameterizedTest(name = "{0}")
        @MethodSource("provideReverseScenarios")
        void createReverseLabel_Scenarios(ReverseScenario scenario) {
            // Setup
            if (scenario.orderFound()) {
                Order order = mock(Order.class);
                when(order.getId()).thenReturn("order-123");
                when(order.getCustomerName()).thenReturn("Cliente Teste");
                when(orderRepository.findById(scenario.orderId().toString())).thenReturn(Optional.of(order));
            } else {
                when(orderRepository.findById(scenario.orderId().toString())).thenReturn(Optional.empty());
            }

            ServiceResult result = mock(ServiceResult.class);
            when(result.success()).thenReturn(scenario.externalSuccess());
            if (scenario.externalSuccess()) {
                when(result.payload()).thenReturn(Map.of("tracking_code", "TRK123", "label_url", "http://label"));
            } else {
                when(result.payload()).thenReturn(Map.of("message", scenario.errorMessage() != null ? scenario.errorMessage() : "Erro"));
            }
            when(orchestrator.execute(any(), any(), any())).thenReturn(result);

            // Execute & Verify
            if (scenario.expectedErrorType() != null) {
                assertThrows(scenario.expectedErrorType(), () -> service.createReverseLabel(scenario.orderId(), scenario.serviceId()));
            } else {
                OrderReverseLabelResponse response = service.createReverseLabel(scenario.orderId(), scenario.serviceId());
                assertEquals(!scenario.externalSuccess(), response.isError());
                if (scenario.externalSuccess()) {
                    assertNotNull(response.getTrackingCode());
                } else {
                    assertEquals(scenario.errorMessage(), response.getMessage());
                }
            }
        }

        static Stream<ReverseScenario> provideReverseScenarios() {
            UUID oid = UUID.randomUUID();
            return Stream.of(
                new ReverseScenario("T01: [CF] Gerar etiqueta reversa com sucesso", oid, 1, true, true, null, null),
                new ReverseScenario("T02: [BC] Pedido não encontrado", UUID.randomUUID(), 1, false, false, null, NotFoundException.class),
                new ReverseScenario("T03: [FE] Falha externa no orquestrador", oid, 1, true, false, "Serviço indisponível", null),
                new ReverseScenario("T04: [SI] IDOR - Tentar gerar reversa para pedido inexistente", UUID.randomUUID(), 1, false, false, null, NotFoundException.class)
            );
        }
    }
}

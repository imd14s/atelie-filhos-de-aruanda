package com.atelie.ecommerce.api.admin.mapper;

import com.atelie.ecommerce.application.dto.admin.StaffNotificationResponseDTO;
import com.atelie.ecommerce.domain.notification.model.StaffNotificationConfig;
import com.atelie.ecommerce.domain.notification.model.StaffNotificationType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class StaffNotificationMapperDDTTest {

    private final StaffNotificationMapper mapper = new StaffNotificationMapper();

    @Nested
    @DisplayName("StaffNotification -> Response Mapping - DDT")
    class ToResponseMapping {

        @ParameterizedTest(name = "{0}")
        @MethodSource("provideNotificationScenarios")
        void toResponse_Scenarios(NotificationScenario scenario) {
            StaffNotificationResponseDTO response = mapper.toResponse(scenario.domain());

            if (scenario.domain() == null) {
                assertNull(response);
            } else {
                assertNotNull(response);
                assertEquals(scenario.domain().getId(), response.id());
                assertEquals(scenario.expectedEventName(), response.eventType());
                assertEquals(scenario.domain().isEnabled(), response.enabled());
            }
        }

        static Stream<NotificationScenario> provideNotificationScenarios() {
            UUID id = UUID.randomUUID();
            UUID userId = UUID.randomUUID();

            StaffNotificationConfig fullConfig = StaffNotificationConfig.builder()
                    .id(id)
                    .userId(userId)
                    .eventType(StaffNotificationType.ORDER_PLACED)
                    .enabled(true)
                    .build();

            StaffNotificationConfig nullEventConfig = StaffNotificationConfig.builder()
                    .id(id)
                    .userId(userId)
                    .eventType(null)
                    .enabled(false)
                    .build();

            return Stream.of(
                new NotificationScenario("T01: [CF] Mapeamento completo com enum", fullConfig, "ORDER_PLACED"),
                new NotificationScenario("T02: [CF] Mapeamento com eventType nulo", nullEventConfig, null),
                new NotificationScenario("T03: [BC] Domínio nulo retorna nulo", null, null)
            );
        }

        record NotificationScenario(String description, StaffNotificationConfig domain, String expectedEventName) {}
    }

    @Nested
    @DisplayName("List Mapping - DDT")
    class ListMapping {

        @ParameterizedTest(name = "{0}")
        @MethodSource("provideListScenarios")
        void toListResponse_Scenarios(ListScenario scenario) {
            List<StaffNotificationResponseDTO> responses = mapper.toResponse(scenario.domains());
            assertEquals(scenario.expectedSize(), responses.size());
        }

        static Stream<ListScenario> provideListScenarios() {
            return Stream.of(
                new ListScenario("T04: [CF] Lista com 2 elementos", List.of(new StaffNotificationConfig(), new StaffNotificationConfig()), 2),
                new ListScenario("T05: [BC] Lista vazia", List.of(), 0),
                new ListScenario("T06: [BC] Lista nula retorna lista vazia", null, 0)
            );
        }

        record ListScenario(String description, List<StaffNotificationConfig> domains, int expectedSize) {}
    }
}

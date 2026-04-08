package com.atelie.ecommerce.api.fiscal.mapper;

import com.atelie.ecommerce.application.dto.fiscal.FiscalIntegrationRequest;
import com.atelie.ecommerce.application.dto.fiscal.FiscalIntegrationResponse;
import com.atelie.ecommerce.domain.fiscal.FiscalIntegration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class FiscalMapperDDTTest {

    @Autowired
    private FiscalMapper mapper;

    @Nested
    @DisplayName("Domain -> Response Mapping - DDT")
    class ToResponseMapping {

        @ParameterizedTest(name = "{0}")
        @MethodSource("provideScenarioData")
        void toEntity_Scenarios(ToResponseScenario scenario) {
            FiscalIntegrationResponse response = mapper.toResponse(scenario.domain());

            if (scenario.domain() == null) {
                assertNull(response);
            } else {
                assertNotNull(response);
                assertEquals(scenario.domain().id(), response.id());
                assertEquals(scenario.domain().providerName(), response.providerName());
                assertEquals(scenario.domain().apiUrl(), response.apiUrl());
                assertEquals(scenario.domain().active(), response.active());
                
                if (scenario.domain().createdAt() != null) {
                    assertNotNull(response.createdAt());
                    assertEquals(
                        LocalDateTime.ofInstant(scenario.domain().createdAt(), ZoneId.systemDefault()), 
                        response.createdAt()
                    );
                }
            }
        }

        static Stream<ToResponseScenario> provideScenarioData() {
            UUID id = UUID.randomUUID();
            Instant now = Instant.now();

            FiscalIntegration full = new FiscalIntegration(id, "Bling!", "https://api.bling.com.br", true, now, now);
            FiscalIntegration minimal = new FiscalIntegration(id, "Focus NFe", "https://api.focusnfe.com.br", false, null, null);

            return Stream.of(
                new ToResponseScenario("T01: [CF] Conversão completa com datas", full),
                new ToResponseScenario("T02: [CF] Conversão com datas nulas", minimal),
                new ToResponseScenario("T03: [BC] Domínio nulo", null)
            );
        }

        record ToResponseScenario(String description, FiscalIntegration domain) {}
    }

    @Nested
    @DisplayName("Request -> Domain Mapping - DDT")
    class ToDomainMapping {

        @ParameterizedTest(name = "{0}")
        @MethodSource("provideRequestScenarios")
        void toDomain_Scenarios(ToDomainScenario scenario) {
            FiscalIntegration domain = mapper.toDomain(scenario.request());

            if (scenario.request() == null) {
                assertNull(domain);
            } else {
                assertNotNull(domain);
                assertEquals(scenario.request().id(), domain.id());
                assertEquals(scenario.request().providerName(), domain.providerName());
                assertEquals(scenario.request().apiUrl(), domain.apiUrl());
                assertEquals(scenario.request().active(), domain.active());
                // createdAt e updatedAt devem ser nulos (ignorados no mapeamento de request)
                assertNull(domain.createdAt());
                assertNull(domain.updatedAt());
            }
        }

        static Stream<ToDomainScenario> provideRequestScenarios() {
            UUID id = UUID.randomUUID();
            FiscalIntegrationRequest request = new FiscalIntegrationRequest(id, "e-notas", "key-123", "https://api.enotas.com.br", true);

            return Stream.of(
                new ToDomainScenario("T04: [CF] Conversão de request para domínio", request),
                new ToDomainScenario("T05: [BC] Request nulo", null)
            );
        }

        record ToDomainScenario(String description, FiscalIntegrationRequest request) {}
    }
}
package com.atelie.ecommerce.api.fiscal;

import com.atelie.ecommerce.api.fiscal.dto.FiscalIntegrationRequest;
import com.atelie.ecommerce.api.fiscal.dto.FiscalIntegrationResponse;
import com.atelie.ecommerce.api.fiscal.mapper.FiscalMapper;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.fiscal.FiscalIntegrationService;
import com.atelie.ecommerce.domain.fiscal.FiscalIntegration;
import com.atelie.ecommerce.domain.exception.BusinessException;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.exception.UnauthorizedException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(FiscalController.class)
class FiscalControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private FiscalIntegrationService fiscalService;

    @MockBean
    private FiscalMapper fiscalMapper;

    private UserPrincipal createMockAdmin() {
        return UserPrincipal.create(
            UUID.randomUUID().toString(),
            "Admin User",
            "admin@example.com",
            "http://photo.url",
            List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_ADMIN")),
            false
        );
    }

    private UserPrincipal createMockUser() {
        return UserPrincipal.create(
            UUID.randomUUID().toString(),
            "Regular User",
            "user@example.com",
            "http://photo.url",
            List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_USER")),
            false
        );
    }

    @Nested
    @DisplayName("Listar Integrações Fiscais")
    class ListIntegrations {

        @ParameterizedTest
        @MethodSource("provideListScenarios")
        @DisplayName("[FISCAL] {0}")
        void listIntegrations_Scenarios(ListScenario scenario) throws Exception {
            UserPrincipal user = scenario.admin() ? createMockAdmin() : createMockUser();
            Page<FiscalIntegration> emptyPage = new PageImpl<>(List.of());
            
            when(fiscalService.findAll(any(Pageable.class))).thenReturn(emptyPage);

            mockMvc.perform(get("/api/fiscal-integrations")
                .with(user(user)))
                .andExpect(scenario.expectedStatus());
        }

        static Stream<ListScenario> provideListScenarios() {
            return Stream.of(
                new ListScenario("T01: Listar integrações como admin", true, status().isOk()),
                new ListScenario("T02: Acesso negado para usuário comum", false, status().isForbidden())
            );
        }

        record ListScenario(String description, boolean admin, org.springframework.test.web.servlet.ResultMatcher expectedStatus) {}
    }

    @Nested
    @DisplayName("Criar Integração Fiscal")
    class CreateIntegration {

        @ParameterizedTest
        @MethodSource("provideCreateScenarios")
        @DisplayName("[FISCAL] {0}")
        void createIntegration_Scenarios(CreateScenario scenario) throws Exception {
            UserPrincipal user = createMockAdmin();
            FiscalIntegrationRequest request = new FiscalIntegrationRequest(
                null,
                scenario.providerName(),
                scenario.apiKey(),
                scenario.apiUrl(),
                scenario.active()
            );

            if (scenario.success()) {
                FiscalIntegration mockIntegration = new FiscalIntegration(
                    UUID.randomUUID(),
                    scenario.providerName(),
                    scenario.apiUrl(),
                    scenario.active(),
                    Instant.now(),
                    Instant.now()
                );
                when(fiscalMapper.toDomain(any())).thenReturn(mockIntegration);
                when(fiscalService.save(any(), any())).thenReturn(mockIntegration);
                when(fiscalMapper.toResponse(any())).thenReturn(new FiscalIntegrationResponse(
                    mockIntegration.id(),
                    mockIntegration.providerName(),
                    mockIntegration.apiUrl(),
                    mockIntegration.active(),
                    null,
                    null
                ));
            } else {
                when(fiscalMapper.toDomain(any())).thenReturn(new FiscalIntegration(
                    null, scenario.providerName(), scenario.apiUrl(), scenario.active(), null, null
                ));
                when(fiscalService.save(any(), any()))
                    .thenThrow(scenario.exception());
            }

            mockMvc.perform(post("/api/fiscal-integrations")
                .with(user(user))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(scenario.expectedStatus());
        }

        static Stream<CreateScenario> provideCreateScenarios() {
            return Stream.of(
                new CreateScenario("T03: Criar integração válida", "Test Provider", "valid-api-key", "https://api.example.com", true, true, null, status().isCreated()),
                new CreateScenario("T04: Provider name vazio", "", "api-key", "https://api.example.com", true, false, new BusinessException("Provider name is required"), status().isBadRequest()),
                new CreateScenario("T05: API key vazia", "Test Provider", "", "https://api.example.com", true, false, new BusinessException("API Key is required"), status().isBadRequest()),
                new CreateScenario("T06: API URL inválida", "Test Provider", "api-key", "invalid-url", true, false, new BusinessException("API URL is required"), status().isBadRequest()),
                new CreateScenario("T07: Active nulo", "Test Provider", "api-key", "https://api.example.com", null, false, new BusinessException("Active status is required"), status().isBadRequest())
            );
        }

        record CreateScenario(String description, String providerName, String apiKey, String apiUrl, Boolean active, boolean success, Exception exception, org.springframework.test.web.servlet.ResultMatcher expectedStatus) {}
    }

    @Nested
    @DisplayName("Atualizar Integração Fiscal")
    class UpdateIntegration {

        @ParameterizedTest
        @MethodSource("provideUpdateScenarios")
        @DisplayName("[FISCAL] {0}")
        void updateIntegration_Scenarios(UpdateScenario scenario) throws Exception {
            UserPrincipal user = createMockAdmin();
            UUID integrationId = UUID.randomUUID();
            FiscalIntegrationRequest request = new FiscalIntegrationRequest(
                integrationId,
                scenario.providerName(),
                scenario.apiKey(),
                scenario.apiUrl(),
                scenario.active()
            );

            if (scenario.success()) {
                FiscalIntegration mockIntegration = new FiscalIntegration(
                    integrationId,
                    scenario.providerName(),
                    scenario.apiUrl(),
                    scenario.active(),
                    Instant.now(),
                    Instant.now()
                );
                when(fiscalMapper.toDomain(any())).thenReturn(mockIntegration);
                when(fiscalService.save(any(), any())).thenReturn(mockIntegration);
                when(fiscalMapper.toResponse(any())).thenReturn(new FiscalIntegrationResponse(
                    mockIntegration.id(),
                    mockIntegration.providerName(),
                    mockIntegration.apiUrl(),
                    mockIntegration.active(),
                    null,
                    null
                ));
            } else {
                when(fiscalMapper.toDomain(any())).thenReturn(new FiscalIntegration(
                    integrationId, scenario.providerName(), scenario.apiUrl(), scenario.active(), null, null
                ));
                when(fiscalService.save(any(), any()))
                    .thenThrow(scenario.exception());
            }

            mockMvc.perform(put("/api/fiscal-integrations/" + integrationId)
                .with(user(user))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(scenario.expectedStatus());
        }

        static Stream<UpdateScenario> provideUpdateScenarios() {
            return Stream.of(
                new UpdateScenario("T08: Atualizar integração existente", "Updated Provider", "new-api-key", "https://api.updated.com", true, true, null, status().isOk()),
                new UpdateScenario("T09: Integração não encontrada", "Non-existent", "api-key", "https://api.example.com", true, false, new NotFoundException("Integration not found"), status().isNotFound()),
                new UpdateScenario("T10: ID mismatch", "Test Provider", "api-key", "https://api.example.com", true, false, new BusinessException("ID mismatch"), status().isBadRequest())
            );
        }

        record UpdateScenario(String description, String providerName, String apiKey, String apiUrl, Boolean active, boolean success, Exception exception, org.springframework.test.web.servlet.ResultMatcher expectedStatus) {}
    }

    @Nested
    @DisplayName("Deletar Integração Fiscal")
    class DeleteIntegration {

        @ParameterizedTest
        @MethodSource("provideDeleteScenarios")
        @DisplayName("[FISCAL] {0}")
        void deleteIntegration_Scenarios(DeleteScenario scenario) throws Exception {
            UserPrincipal user = createMockAdmin();
            UUID integrationId = UUID.randomUUID();

            when(fiscalService.existsById(integrationId)).thenReturn(scenario.exists());
            if (scenario.success()) {
                doNothing().when(fiscalService).deleteById(eq(integrationId), any());
            } else {
                doThrow(scenario.exception()).when(fiscalService).deleteById(eq(integrationId), any());
            }

            mockMvc.perform(delete("/api/fiscal-integrations/" + integrationId)
                .with(user(user)))
                .andExpect(scenario.expectedStatus());
        }

        static Stream<DeleteScenario> provideDeleteScenarios() {
            return Stream.of(
                new DeleteScenario("T11: Deletar integração existente", true, true, null, status().isNoContent()),
                new DeleteScenario("T12: Integração não encontrada", false, false, null, status().isNotFound()),
                new DeleteScenario("T13: Erro ao deletar", true, false, new BusinessException("Cannot delete active integration"), status().isBadRequest())
            );
        }

        record DeleteScenario(String description, boolean exists, boolean success, Exception exception, org.springframework.test.web.servlet.ResultMatcher expectedStatus) {}
    }
}
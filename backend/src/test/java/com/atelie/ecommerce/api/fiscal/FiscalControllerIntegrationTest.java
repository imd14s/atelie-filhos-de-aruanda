package com.atelie.ecommerce.api.fiscal;

import com.atelie.ecommerce.EcommerceApplication;
import com.atelie.ecommerce.application.dto.fiscal.FiscalIntegrationRequest;
import com.atelie.ecommerce.application.dto.fiscal.FiscalIntegrationResponse;
import com.atelie.ecommerce.api.fiscal.mapper.FiscalMapper;
import com.atelie.ecommerce.application.service.fiscal.FiscalIntegrationService;
import com.atelie.ecommerce.domain.fiscal.FiscalIntegration;
import com.atelie.ecommerce.domain.exception.BusinessException;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

@SpringBootTest(classes = EcommerceApplication.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FiscalControllerIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@MockBean
	private FiscalIntegrationService fiscalService;

	@MockBean
	private FiscalMapper fiscalMapper;

	@Nested
	@DisplayName("Listar Integrações Fiscais")
	class ListIntegrations {

		@Test
		@WithMockUser(roles = "ADMIN")
		@DisplayName("[FISCAL] T01: Listar integrações como admin")
		void listIntegrations_ShouldReturn200() throws Exception {
			Page<FiscalIntegration> emptyPage = new PageImpl<>(List.of(), Pageable.ofSize(10), 0);
			when(fiscalService.findAll(any(Pageable.class))).thenReturn(emptyPage);
			when(fiscalMapper.toResponse(any())).thenReturn(new FiscalIntegrationResponse(
				UUID.randomUUID(), "Test", "https://test.com", true, null, null
			));

			mockMvc.perform(get("/api/fiscal-integrations"))
				.andExpect(status().isOk());
		}
	}

	@Nested
	@DisplayName("Criar Integração Fiscal")
	class CreateIntegration {

		@ParameterizedTest
		@MethodSource("provideCreateScenarios")
		@WithMockUser(roles = "ADMIN")
		@DisplayName("[FISCAL] {0}")
		void createIntegration_Scenarios(CreateScenario scenario) throws Exception {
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
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(request)))
				.andExpect(scenario.expectedStatus());
		}

			static Stream<CreateScenario> provideCreateScenarios() {
			return Stream.of(
				new CreateScenario("T02: Criar integração válida", "Test Provider", "valid-api-key", "https://api.example.com", true, true, null, status().isCreated()),
				new CreateScenario("T03: Provider name whitespace", "   ", "api-key", "https://api.example.com", true, false, new BusinessException("Provider name is required"), status().is(422)),
				new CreateScenario("T04: API key whitespace", "Test Provider", "   ", "https://api.example.com", true, false, new BusinessException("API Key is required"), status().is(422)),
				new CreateScenario("T05: API URL inválida", "Test Provider", "api-key", "invalid-url", true, false, new BusinessException("API URL is required"), status().is(422)),
				new CreateScenario("T06: Active nulo", "Test Provider", "api-key", "https://api.example.com", false, false, new BusinessException("Active status is required"), status().is(422))
			);
		}

		record CreateScenario(String description, String providerName, String apiKey, String apiUrl, Boolean active, boolean success, Exception exception, org.springframework.test.web.servlet.ResultMatcher expectedStatus) {}
	}

	@Nested
	@DisplayName("Atualizar Integração Fiscal")
	class UpdateIntegration {

		@ParameterizedTest
		@MethodSource("provideUpdateScenarios")
		@WithMockUser(roles = "ADMIN")
		@DisplayName("[FISCAL] {0}")
		void updateIntegration_Scenarios(UpdateScenario scenario) throws Exception {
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
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(request)))
				.andExpect(scenario.expectedStatus());
		}

		static Stream<UpdateScenario> provideUpdateScenarios() {
			return Stream.of(
				new UpdateScenario("T07: Atualizar integração existente", "Updated Provider", "new-api-key", "https://api.updated.com", true, true, null, status().isOk()),
				new UpdateScenario("T08: Integração não encontrada", "Non-existent", "api-key", "https://api.example.com", true, false, new NotFoundException("Integration not found"), status().isNotFound()),
				new UpdateScenario("T09: ID mismatch", "Test Provider", "api-key", "https://api.example.com", true, false, new BusinessException("ID mismatch"), status().is(422))
			);
		}

		record UpdateScenario(String description, String providerName, String apiKey, String apiUrl, Boolean active, boolean success, Exception exception, org.springframework.test.web.servlet.ResultMatcher expectedStatus) {}
	}

	@Nested
	@DisplayName("Deletar Integração Fiscal")
	class DeleteIntegration {

		@Test
		@WithMockUser(roles = "ADMIN")
		@DisplayName("[FISCAL] T10: Deletar integração existente")
		void deleteIntegration_ShouldReturn204() throws Exception {
			UUID integrationId = UUID.randomUUID();

			when(fiscalService.existsById(integrationId)).thenReturn(true);
			doNothing().when(fiscalService).deleteById(eq(integrationId), any());

			mockMvc.perform(delete("/api/fiscal-integrations/" + integrationId))
				.andExpect(status().isNoContent());
		}

		@Test
		@WithMockUser(roles = "ADMIN")
		@DisplayName("[FISCAL] T11: Integração não encontrada")
		void deleteIntegration_NotFound_ShouldReturn404() throws Exception {
			UUID integrationId = UUID.randomUUID();

			when(fiscalService.existsById(integrationId)).thenReturn(false);

			mockMvc.perform(delete("/api/fiscal-integrations/" + integrationId))
				.andExpect(status().isNotFound());
		}

		@Test
		@WithMockUser(roles = "ADMIN")
		@DisplayName("[FISCAL] T12: Erro ao deletar")
		void deleteIntegration_Error_ShouldReturn422() throws Exception {
			UUID integrationId = UUID.randomUUID();

			when(fiscalService.existsById(integrationId)).thenReturn(true);
			doThrow(new BusinessException("Cannot delete active integration")).when(fiscalService).deleteById(eq(integrationId), any());

			mockMvc.perform(delete("/api/fiscal-integrations/" + integrationId))
				.andExpect(status().is(422));
		}
	}
}

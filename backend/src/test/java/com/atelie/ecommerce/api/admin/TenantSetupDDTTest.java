package com.atelie.ecommerce.api.admin;

import com.atelie.ecommerce.application.dto.admin.TenantSetupRequestDTO;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.stream.Stream;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * DDT: Testes Orientados a Dados para Configuração Inicial do Tenant (Setup Wizard).
 * Segue o padrão de Data-Driven Testing com matrizes de cenários.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
public class TenantSetupDDTTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private static final String BASE_URL = "/api/admin/tenant-setup";

    /**
     * Matriz de Dados (DDT): Cenários de Configuração de Tenant
     */
    private record TenantSetupScenario(
            String description,
            String name,
            String descriptionField,
            String address,
            String city,
            String phone,
            int expectedStatus,
            String expectedErrorField
    ) {}

    private static Stream<Arguments> tenantSetupScenarios() {
        return Stream.of(
            // [Caminho Feliz]
            Arguments.of(new TenantSetupScenario(
                "Sucesso: Configuração completa válida",
                "Minha Loja Teste",
                "Loja virtual de produtos artesanais",
                "Rua das Flores, 123",
                "São Paulo",
                "(11) 99999-9999",
                201, null)),

            // [Fronteiras & Validação]
            Arguments.of(new TenantSetupScenario(
                "Fronteira: Nome mínimo (2 caracteres)",
                "AB",
                "Descrição válida",
                "Rua Teste",
                "Cidade",
                "11999999999",
                201, null)),

            Arguments.of(new TenantSetupScenario(
                "Fronteira: Nome máximo (100 caracteres)",
                "A".repeat(100),
                "Descrição válida",
                "Rua Teste",
                "Cidade",
                "11999999999",
                201, null)),

            Arguments.of(new TenantSetupScenario(
                "Erro: Nome muito curto (1 caractere)",
                "A",
                "Descrição válida",
                "Rua Teste",
                "Cidade",
                "11999999999",
                422, "name")),

            Arguments.of(new TenantSetupScenario(
                "Erro: Nome vazio",
                "",
                "Descrição válida",
                "Rua Teste",
                "Cidade",
                "11999999999",
                422, "name")),

            // [Falhas de Domínio / Validação]
            Arguments.of(new TenantSetupScenario(
                "Fronteira: Descrição máxima (500 chars)",
                "Loja Teste",
                "D".repeat(500),
                "Rua Teste",
                "Cidade",
                "11999999999",
                201, null)),

            Arguments.of(new TenantSetupScenario(
                "Fronteira: Endereço máximo (255 chars)",
                "Loja Teste",
                "Descrição",
                "A".repeat(255),
                "Cidade",
                "11999999999",
                201, null)),

            Arguments.of(new TenantSetupScenario(
                "Fronteira: Cidade máxima (100 chars)",
                "Loja Teste",
                "Descrição",
                "Rua Teste",
                "C".repeat(100),
                "11999999999",
                201, null)),

            Arguments.of(new TenantSetupScenario(
                "Fronteira: Telefone máximo (20 chars)",
                "Loja Teste",
                "Descrição",
                "Rua Teste",
                "Cidade",
                "1".repeat(20),
                201, null)),

		// [Segurança / Resiliência]
		// Tests de segurança - SQL Injection e XSS devem ser REJEITADOS (422)
		// O backend retorna 422 Unprocessable Entity para conteúdo malicioso
		Arguments.of(new TenantSetupScenario(
			"Segurança: SQL Injection no nome deve ser rejeitado",
			"\'; DROP TABLE tenants;--",
			"Descrição",
			"Rua Teste",
			"Cidade",
			"11999999999",
			422, "name")),

		Arguments.of(new TenantSetupScenario(
			"Segurança: XSS no nome deve ser rejeitado",
			"<script>alert(1)</script>",
			"Descrição",
			"Rua Teste",
			"Cidade",
			"11999999999",
			422, "name")),

		Arguments.of(new TenantSetupScenario(
			"Segurança: HTML no description deve ser rejeitado",
			"Loja Teste",
			"<img src=x onerror=alert(1)>",
			"Rua Teste",
			"Cidade",
			"11999999999",
			422, "description"))
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("tenantSetupScenarios")
    @WithMockUser(roles = "ADMIN")
    void testTenantSetupScenarios(TenantSetupScenario scenario) throws Exception {
        TenantSetupRequestDTO request = new TenantSetupRequestDTO(
            scenario.name(),
            scenario.descriptionField(),
            scenario.address(),
            scenario.city(),
            scenario.phone(),
            null
        );

        var requestBuilder = post(BASE_URL)
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request));

        var resultActions = mockMvc.perform(requestBuilder);

		if (scenario.expectedStatus() == 201) {
			resultActions
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").exists())
				.andExpect(jsonPath("$.name").value(scenario.name()))
				.andExpect(jsonPath("$.setupComplete").value(true));
		} else if (scenario.expectedStatus() == 422 && scenario.expectedErrorField() != null) {
			resultActions
				.andExpect(status().isUnprocessableEntity())
				.andExpect(jsonPath("$.errors." + scenario.expectedErrorField()).exists());
		} else {
			resultActions
				.andExpect(status().is(scenario.expectedStatus()));
		}
    }

    /**
     * Teste: GET /tenant-setup - Retornar status atual
     */
    @ParameterizedTest
    @MethodSource("tenantSetupScenarios")
    @WithMockUser(roles = "ADMIN")
    void testGetSetupStatus(TenantSetupScenario scenario) throws Exception {
        // First setup
        TenantSetupRequestDTO request = new TenantSetupRequestDTO(
            "Loja Teste", "Descrição", "Rua", "Cidade", "11999999999", null
        );
        
        mockMvc.perform(post(BASE_URL)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isCreated());

        // Then get status
        mockMvc.perform(get(BASE_URL))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").exists())
            .andExpect(jsonPath("$.setupComplete").value(true));
    }

/**
 * Teste: PUT /tenant-setup - Atualizar configuração
 * Usa apenas cenários válidos para update
 */
@Test
@WithMockUser(roles = "ADMIN")
void testUpdateSetup_ValidData() throws Exception {
// First create
TenantSetupRequestDTO createRequest = new TenantSetupRequestDTO(
"Loja Original", "Descrição Original", "Rua Original", "Cidade", "11999999999", null
);

mockMvc.perform(post(BASE_URL)
.contentType(MediaType.APPLICATION_JSON)
.content(objectMapper.writeValueAsString(createRequest)))
.andExpect(status().isCreated());

// Then update with valid data
TenantSetupRequestDTO updateRequest = new TenantSetupRequestDTO(
"Loja Atualizada", "Descrição Atualizada", "Rua Atualizada", "Cidade Atualizada", "11988888888", null
);

mockMvc.perform(put(BASE_URL)
.contentType(MediaType.APPLICATION_JSON)
.content(objectMapper.writeValueAsString(updateRequest)))
.andExpect(status().isOk());
}

/**
 * Teste: PUT /tenant-setup - Tentar atualizar com dados inválidos (nome curto)
 */
@Test
@WithMockUser(roles = "ADMIN")
void testUpdateSetup_InvalidNameTooShort() throws Exception {
// First create
TenantSetupRequestDTO createRequest = new TenantSetupRequestDTO(
"Loja Original", "Descrição Original", "Rua Original", "Cidade", "11999999999", null
);

mockMvc.perform(post(BASE_URL)
.contentType(MediaType.APPLICATION_JSON)
.content(objectMapper.writeValueAsString(createRequest)))
.andExpect(status().isCreated());

// Then try to update with invalid data (name too short)
TenantSetupRequestDTO updateRequest = new TenantSetupRequestDTO(
"A", "Descrição", "Rua", "Cidade", "11999999999", null
);

mockMvc.perform(put(BASE_URL)
.contentType(MediaType.APPLICATION_JSON)
.content(objectMapper.writeValueAsString(updateRequest)))
.andExpect(status().isUnprocessableEntity());
}

/**
 * Teste: PUT /tenant-setup - Tentar atualizar com nome vazio
 */
@Test
@WithMockUser(roles = "ADMIN")
void testUpdateSetup_InvalidEmptyName() throws Exception {
// First create
TenantSetupRequestDTO createRequest = new TenantSetupRequestDTO(
"Loja Original", "Descrição Original", "Rua Original", "Cidade", "11999999999", null
);

mockMvc.perform(post(BASE_URL)
.contentType(MediaType.APPLICATION_JSON)
.content(objectMapper.writeValueAsString(createRequest)))
.andExpect(status().isCreated());

// Then try to update with empty name
TenantSetupRequestDTO updateRequest = new TenantSetupRequestDTO(
"", "Descrição", "Rua", "Cidade", "11999999999", null
);

mockMvc.perform(put(BASE_URL)
.contentType(MediaType.APPLICATION_JSON)
.content(objectMapper.writeValueAsString(updateRequest)))
.andExpect(status().isUnprocessableEntity());
}

    /**
     * Teste: GET /tenant-setup/validate - Validar status
     */
    @Test
    @WithMockUser(roles = "ADMIN")
    void testValidateSetup() throws Exception {
        mockMvc.perform(get(BASE_URL + "/validate"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.complete").exists());
    }
}
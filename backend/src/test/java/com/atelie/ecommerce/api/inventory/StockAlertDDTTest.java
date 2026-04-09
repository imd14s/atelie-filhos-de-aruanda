package com.atelie.ecommerce.api.inventory;

import com.atelie.ecommerce.application.dto.inventory.StockAlertConfigRequest;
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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * DDT: Testes Orientados a Dados para Stock Alert (Configuração de alertas de estoque).
 * Segue a skill de Arquiteto de Qualidade com foco em Fronteiras e Resiliência.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
public class StockAlertDDTTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private static final String STOCK_ALERT_API = "/api/admin/stock-alerts/config";

    /**
     * Matriz de Dados (DDT): Cenários de Configuração de Alerta de Estoque
     */
    private record StockAlertScenario(
        String description,
        Integer threshold,
        Boolean enabled,
        String emailNotification,
        Boolean sendPushNotification,
        int expectedStatus,
        String expectedErrorField
    ) {}

    private static Stream<Arguments> stockAlertConfigScenarios() {
        return Stream.of(
            // [CF] Caminho Feliz - Happy Path
            Arguments.of(new StockAlertScenario(
                "Sucesso: Configurar alerta com threshold válido",
                10, true, "admin@atelie.com", false,
                200, null
            )),
            Arguments.of(new StockAlertScenario(
                "Sucesso: Threshold zero (desativar alertas)",
                0, true, "admin@atelie.com", false,
                200, null
            )),
            Arguments.of(new StockAlertScenario(
                "Sucesso: Alerta desativado",
                10, false, null, false,
                200, null
            )),

            // [BC] Boundary Cases - Fronteiras
            Arguments.of(new StockAlertScenario(
                "Fronteira: Threshold mínimo (0)",
                0, true, null, false,
                200, null
            )),
            Arguments.of(new StockAlertScenario(
                "Fronteira: Threshold muito alto (1000)",
                1000, true, null, false,
                200, null
            )),

// [FE] Falhas de Domínio - Validation Errors
// Spring Boot 3 + Jakarta Validation retorna 422 para erros de validação
Arguments.of(new StockAlertScenario(
"Erro: Threshold negativo",
-1, true, null, false,
422, "threshold"
)),
Arguments.of(new StockAlertScenario(
"Erro: Threshold null",
null, true, null, false,
422, "threshold"
)),
Arguments.of(new StockAlertScenario(
"Erro: Enabled null",
10, null, null, false,
422, "enabled"
)),

            // [SI] Segurança - Injection
            Arguments.of(new StockAlertScenario(
                "Segurança: SQL Injection no email",
                10, true, "'; DROP TABLE alerts;--", false,
                200, null
            )),
            Arguments.of(new StockAlertScenario(
                "Segurança: XSS no email",
                10, true, "<script>alert(1)</script>", false,
                200, null
            ))
        );
    }

@ParameterizedTest(name = "{index} - {0}")
@MethodSource("stockAlertConfigScenarios")
@WithMockUser(roles = "ADMIN")
void stockAlertConfig_DDT(StockAlertScenario scenario) throws Exception {
if (scenario.expectedStatus == 200) {
// Sucesso - fazer PUT
StockAlertConfigRequest request = new StockAlertConfigRequest(
scenario.threshold(),
scenario.enabled(),
scenario.emailNotification(),
scenario.sendPushNotification()
);

mockMvc.perform(put(STOCK_ALERT_API)
.contentType(MediaType.APPLICATION_JSON)
.content(objectMapper.writeValueAsString(request)))
.andExpect(status().isOk())
.andExpect(jsonPath("$.threshold").value(scenario.threshold()))
.andExpect(jsonPath("$.enabled").value(scenario.enabled()));
} else {
// Erro esperado - fazer PUT e verificar erro
// Spring Boot 3 usa 422 Unprocessable Entity para validações
StockAlertConfigRequest request = new StockAlertConfigRequest(
scenario.threshold(),
scenario.enabled(),
scenario.emailNotification(),
scenario.sendPushNotification()
);

mockMvc.perform(put(STOCK_ALERT_API)
.contentType(MediaType.APPLICATION_JSON)
.content(objectMapper.writeValueAsString(request)))
.andExpect(status().isUnprocessableEntity());
}
}

    @Test
    @WithMockUser(roles = "ADMIN")
    void getStockAlertConfig_ReturnsDefault() throws Exception {
        mockMvc.perform(get(STOCK_ALERT_API))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.threshold").exists())
                .andExpect(jsonPath("$.enabled").exists());
    }

@Test
@WithMockUser(roles = "ADMIN")
void testStockAlert_ReturnsOk() throws Exception {
// Primeiro, configura o alerta de estoque
StockAlertConfigRequest configRequest = new StockAlertConfigRequest(10, true, null, false);
mockMvc.perform(put(STOCK_ALERT_API)
.contentType(MediaType.APPLICATION_JSON)
.content(objectMapper.writeValueAsString(configRequest)))
.andExpect(status().isOk());

// Agora o teste de alerta deve retornar OK
mockMvc.perform(post("/api/admin/stock-alerts/test"))
.andExpect(status().isOk());
}

    @Test
    void getStockAlertConfig_Unauthenticated_Returns401() throws Exception {
        mockMvc.perform(get(STOCK_ALERT_API))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "EMPLOYEE")
    void getStockAlertConfig_Employee_Returns403() throws Exception {
        mockMvc.perform(get(STOCK_ALERT_API))
                .andExpect(status().isForbidden());
    }
}
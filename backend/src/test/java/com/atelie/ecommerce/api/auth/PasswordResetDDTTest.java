package com.atelie.ecommerce.api.auth;

import com.atelie.ecommerce.api.auth.dto.PasswordResetRequest;
import com.atelie.ecommerce.api.auth.dto.ResetPasswordCommitRequest;
import com.atelie.ecommerce.application.service.auth.PasswordResetService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.stream.Stream;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * DDT: Testes Orientados a Dados para o Fluxo de Reset de Senha.
 * Cobre Fase 5: Santificação RESTful e a skill DDT (Data-Driven Testing).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class PasswordResetDDTTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private PasswordResetService passwordResetService;

    // --- Cenários para Solicitação de Reset ---

    private record RequestScenario(
            String description,
            String email,
            int expectedStatus
    ) {}

    private static Stream<Arguments> requestScenarios() {
        return Stream.of(
            Arguments.of(new RequestScenario("Sucesso: Email válido", "user@example.com", 200)),
            Arguments.of(new RequestScenario("Erro: Email inválido", "not-an-email", 400)),
            Arguments.of(new RequestScenario("Erro: Email em branco", "", 400)),
            Arguments.of(new RequestScenario("Erro: Email nulo", null, 400))
        );
    }

    @ParameterizedTest(name = "{index} - {0}")
    @MethodSource("requestScenarios")
    void requestReset_DDT(RequestScenario scenario) throws Exception {
        PasswordResetRequest request = new PasswordResetRequest(scenario.email());
        
        doNothing().when(passwordResetService).requestReset(anyString());

        mockMvc.perform(post("/api/auth/password-reset/requests")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().is(scenario.expectedStatus()));
    }

    // --- Cenários para Confirmação de Reset ---

    private record ConfirmScenario(
            String description,
            String token,
            String newPassword,
            int expectedStatus,
            Exception serviceException
    ) {}

    private static Stream<Arguments> confirmScenarios() {
        return Stream.of(
            // Sucesso
            Arguments.of(new ConfirmScenario("Sucesso: Dados válidos", "token-valid", "novaSenha123", 201, null)),
            
            // Validações de DTO
            Arguments.of(new ConfirmScenario("Erro: Token em branco", "", "senha123", 400, null)),
            Arguments.of(new ConfirmScenario("Erro: Senha muito curta", "token", "123", 400, null)),
            Arguments.of(new ConfirmScenario("Erro: Senha em branco", "token", "", 400, null)),
            
            // Erros de Negócio (Service)
            Arguments.of(new ConfirmScenario("Erro: Token inválido/expirado", "token-inv", "senha123", 400, new IllegalArgumentException("Token inválido")))
        );
    }

    @ParameterizedTest(name = "{index} - {0}")
    @MethodSource("confirmScenarios")
    void confirmReset_DDT(ConfirmScenario scenario) throws Exception {
        ResetPasswordCommitRequest request = new ResetPasswordCommitRequest(scenario.token(), scenario.newPassword());
        
        if (scenario.serviceException() != null) {
            doThrow(scenario.serviceException()).when(passwordResetService).resetPassword(anyString(), anyString());
        } else {
            doNothing().when(passwordResetService).resetPassword(anyString(), anyString());
        }

        mockMvc.perform(post("/api/auth/password-reset/confirmations")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().is(scenario.expectedStatus()));
    }
}

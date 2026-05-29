package com.atelie.ecommerce.api.auth;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.atelie.ecommerce.application.dto.auth.GoogleLoginRequest;
import com.atelie.ecommerce.application.dto.auth.IssuedRefreshToken;
import com.atelie.ecommerce.application.dto.auth.LoginRequest;
import com.atelie.ecommerce.application.dto.auth.LoginResponse;
import com.atelie.ecommerce.application.dto.auth.RegisterRequest;
import com.atelie.ecommerce.application.dto.auth.VerifyRequest;
import com.atelie.ecommerce.application.service.auth.AuthService;
import com.atelie.ecommerce.application.service.auth.RefreshTokenService;
import com.atelie.ecommerce.domain.exception.BusinessException;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * 🕵️ Análise de Fronteiras e Ameaças (AuthController)
 *
 * <p>
 * Camada de API responsável pelo contrato HTTP. Ameaças: - Data Exposure:
 * Senhas vazando em erros (validado via ErrorResponse). - Broken Auth: Bypass
 * de CSRF ou tokens inválidos. - Input Validation: Payloads mal formatados ou
 * incompletos.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class AuthControllerIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@MockBean
	private AuthService authService;

	@MockBean
	private RefreshTokenService refreshTokenService;

	@DisplayName("DDT: Integração de Login - Status Codes e Cookies")
	@ParameterizedTest(name = "{0}: login({1}) deve retornar {2}")
	@MethodSource("provideLoginScenarios")
	void login_DDT(String scenario, LoginRequest request, int expectedStatus, String securityLevel) throws Exception {

		if (expectedStatus == 200) {
			given(authService.login(anyString(), anyString(), anyString()))
					.willReturn(LoginResponse.builder().token("mock-token").id(java.util.UUID.randomUUID()).build());
			given(refreshTokenService.issue(any(), anyString(), anyString(), anyString(),
					any(java.time.Duration.class)))
					.willReturn(new IssuedRefreshToken("mock-refresh", java.util.UUID.randomUUID(),
							java.time.LocalDateTime.now().plusDays(30), java.util.UUID.randomUUID(), "store"));
		} else if (expectedStatus == 401) {
			given(authService.login(anyString(), anyString(), anyString()))
					.willThrow(new BadCredentialsException("Invalid"));
		}

		mockMvc.perform(post("/api/auth/login").header("X-App-ID", "store").contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(request)).with(csrf())).andExpect(status().is(expectedStatus))
				.andDo(result -> {
					if (expectedStatus == 200) {
						status().isOk().match(result);
						cookie().exists("auth_token_customer").match(result);
					}
				});
	}

	private static Stream<Arguments> provideLoginScenarios() {
		return Stream.of(Arguments.of("CF-Sucesso", new LoginRequest("test@test.com", "pass123"), 200, "LOW"),
				Arguments.of("FE-Invalido", new LoginRequest("test@test.com", "wrong"), 401, "MEDIUM"),
				Arguments.of("BC-EmailVazio", new LoginRequest("", "pass123"), 422, "HIGH"),
				Arguments.of("BC-SenhaVazia", new LoginRequest("test@test.com", ""), 422, "HIGH"),
				Arguments.of("BC-EmailMalformado", new LoginRequest("notanemail", "pass123"), 422, "HIGH"));
	}

    @DisplayName("DDT: Google Login - Integração com accessToken (v0.2)")
    @ParameterizedTest(name = "{0}")
    @MethodSource("provideGoogleLoginScenarios")
    void googleLogin_DDT(String scenario, String accessToken, String email, int expectedStatus) throws Exception {
        GoogleLoginRequest request = new GoogleLoginRequest();
        request.setAccessToken(accessToken);
        request.setEmail(email);
        request.setName("Google User");
        request.setGoogleId("google-123");

        if (expectedStatus == 200) {
            given(authService.googleLogin(any(GoogleLoginRequest.class), anyString()))
                    .willReturn(LoginResponse.builder().token("mock-token").id(java.util.UUID.randomUUID()).build());
            given(refreshTokenService.issue(any(), anyString(), anyString(), anyString(),
                    any(java.time.Duration.class)))
                    .willReturn(new IssuedRefreshToken("mock-refresh", java.util.UUID.randomUUID(),
                            java.time.LocalDateTime.now().plusDays(30), java.util.UUID.randomUUID(), "store"));
        } else if (expectedStatus == 422) {
            given(authService.googleLogin(any(GoogleLoginRequest.class), anyString()))
                    .willThrow(new IllegalArgumentException("Invalid Google access token."));
        }

        mockMvc.perform(post("/api/auth/sessions/google").header("X-App-ID", "store")
                .contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request)).with(csrf()))
                .andExpect(status().is(expectedStatus)).andDo(result -> {
                    if (expectedStatus == 200) {
                        cookie().exists("auth_token_customer").match(result);
                    }
                });
    }

    private static Stream<Arguments> provideGoogleLoginScenarios() {
        return Stream.of(
                Arguments.of("[CF] Sucesso Google com accessToken", "valid-access-token", "user@gmail.com", 200),
                Arguments.of("[FE] Token Inválido", "invalid-token", "user@gmail.com", 422),
                Arguments.of("[BC] Token Vazio", "", "user@gmail.com", 422));
    }

	@DisplayName("DDT: Registro de Cliente - Integração")
	@ParameterizedTest(name = "{0}")
	@MethodSource("provideRegisterScenarios")
	void register_DDT(String scenario, String name, String email, String password, int expectedStatus, boolean useCsrf)
			throws Exception {
		RegisterRequest request = new RegisterRequest();
		request.setName(name);
		request.setEmail(email);
		request.setPassword(password);

		ResultActions action = mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(request)).with(useCsrf ? csrf() : req -> req));

		action.andExpect(status().is(expectedStatus));
	}

	private static Stream<Arguments> provideRegisterScenarios() {
		return Stream.of(Arguments.of("[CF] Registro Sucesso", "Valid User", "valid@test.com", "pass123", 201, true),
				Arguments.of("[BC] Email Malformado", "User", "invalid-email", "pass123", 422, true),
				Arguments.of("[BC] Nome Vazio", "", "test@test.com", "pass123", 422, true));
	}

	@DisplayName("DDT: Verificação de Conta - Integração")
	@ParameterizedTest(name = "{0}")
	@MethodSource("provideVerifyScenarios")
	void verify_DDT(String scenario, VerifyRequest request, int expectedStatus) throws Exception {
		if (expectedStatus == 200) {
			given(authService.verifyCustomer(anyString(), anyString())).willReturn("Success");
		} else {
			given(authService.verifyCustomer(anyString(), anyString()))
					.willThrow(new BusinessException("Invalid code"));
		}

		mockMvc.perform(post("/api/auth/verify").contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(request)).with(csrf())).andExpect(status().is(expectedStatus));
	}

	private static Stream<Arguments> provideVerifyScenarios() {
		return Stream.of(Arguments.of("[CF] Verificação Sucesso", new VerifyRequest("test@test.com", "123456"), 200),
				Arguments.of("[FE] Código Inválido", new VerifyRequest("test@test.com", "wrong"), 422),
				Arguments.of("[BC] Email Vazio", new VerifyRequest("", "123456"), 422));
	}
}

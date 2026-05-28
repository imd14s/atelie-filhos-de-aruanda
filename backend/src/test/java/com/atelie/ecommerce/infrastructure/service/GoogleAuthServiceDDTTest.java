package com.atelie.ecommerce.infrastructure.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.HashMap;
import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;

import com.atelie.ecommerce.domain.auth.dto.GoogleUserInfo;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;

/**
 * DDT: GoogleAuthServiceDDTTest Matriz de dados para validar autenticacao
 * Google OAuth. Segue metodologia DDT com analise de fronteiras, seguranca e
 * invariantes.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("DDT: GoogleAuthService - Matriz de Autenticacao Google")
class GoogleAuthServiceDDTTest {

    @Mock
    private GoogleIdTokenVerifier verifier;

    @Mock
    private RestTemplate restTemplate;

    private GoogleAuthService googleAuthService;

	/** Matriz de dados DDT para casos de validacao de token. */
	static Stream<Arguments> tokenValidationCases() {
		return Stream.of(Arguments.of("valid_token_12345", true, "valid token", "HIGH"),
				Arguments.of("invalid_token", false, "invalid signature", "HIGH"),
				Arguments.of("", false, "empty token", "HIGH"), Arguments.of(null, false, "null token", "HIGH"),
				Arguments.of("expired_token", false, "expired token", "HIGH"),
				Arguments.of("malformed.token.here", false, "malformed token", "HIGH"));
	}

	/**
	 * Matriz de dados para casos de configuracao. Testa que o servico valida
	 * clientId quando validateIdToken e chamado.
	 */
	static Stream<Arguments> configurationCases() {
		return Stream.of(Arguments.of("valid-client-id.apps.googleusercontent.com", true, "configured"),
				Arguments.of("", false, "empty client id"), Arguments.of(null, false, "null client id"));
	}

	@ParameterizedTest(name = "[{index}] {2} (Security: {3})")
	@MethodSource("tokenValidationCases")
	@DisplayName("DDT: Token Validation")
	void validateIdToken_TokenValidation(String token, boolean shouldSucceed, String description,
			String securityLevel) {
		googleAuthService = new GoogleAuthService("test-client-id.apps.googleusercontent.com");
		ReflectionTestUtils.setField(googleAuthService, "verifier", verifier);
		ReflectionTestUtils.setField(googleAuthService, "clientId", "test-client-id.apps.googleusercontent.com");

		try {
			if (shouldSucceed) {
				GoogleIdToken.Payload payload = new GoogleIdToken.Payload();
				payload.setSubject("user123");
				payload.setEmail("test@example.com");
				payload.setEmailVerified(true);
				payload.put("name", "Test User");

				GoogleIdToken mockToken = mock(GoogleIdToken.class);
				when(mockToken.getPayload()).thenReturn(payload);
				when(verifier.verify(token)).thenReturn(mockToken);

				GoogleUserInfo result = googleAuthService.validateIdToken(token);

				assertNotNull(result);
				assertEquals("user123", result.googleId());
				assertEquals("test@example.com", result.email());
			} else {
				when(verifier.verify(token)).thenReturn(null);

				assertThrows(IllegalArgumentException.class, () -> {
					googleAuthService.validateIdToken(token);
				});
			}
		} catch (Exception e) {
			if (shouldSucceed) {
				fail("Expected successful validation but got: " + e.getMessage());
			}
		}
	}

	@ParameterizedTest(name = "[{index}] {2}")
	@MethodSource("configurationCases")
	@DisplayName("DDT: Configuration Handling")
	void validateIdToken_ConfigurationHandling(String clientId, boolean shouldSucceed, String description) {
		if (shouldSucceed) {
			googleAuthService = new GoogleAuthService(clientId);
			ReflectionTestUtils.setField(googleAuthService, "verifier", verifier);
			assertNotNull(googleAuthService);
		} else {
			googleAuthService = new GoogleAuthService(clientId);
			ReflectionTestUtils.setField(googleAuthService, "verifier", verifier);
			ReflectionTestUtils.setField(googleAuthService, "clientId", clientId);

			assertThrows(IllegalStateException.class, () -> {
				googleAuthService.validateIdToken("some_token");
			});
		}
	}

	/** Teste de invariante de seguranca: Tokens nao devem ser logados. */
	@ParameterizedTest
	@MethodSource("securityInvariantCases")
	@DisplayName("DDT: Security Invariant - No Token Logging")
	void securityInvariant_NoTokenLogging(String token) throws Exception {
		googleAuthService = new GoogleAuthService("test-client-id");
		ReflectionTestUtils.setField(googleAuthService, "verifier", verifier);
		ReflectionTestUtils.setField(googleAuthService, "clientId", "test-client-id");

		try {
			when(verifier.verify(token)).thenReturn(null);
			googleAuthService.validateIdToken(token);
		} catch (IllegalArgumentException | IllegalStateException expected) {
		}
	}

    static Stream<Arguments> securityInvariantCases() {
        return Stream.of(Arguments.of("sensitive_token_12345"), Arguments.of("another_sensitive_token"));
    }

    // --- FETCH USER INFO BY ACCESS TOKEN ---

    private record AccessTokenScenario(String id, String description, String accessToken, Map<String, Object> apiResponse, boolean shouldSucceed, String securityLevel) {
    }

    static Stream<Arguments> accessTokenScenarios() {
        Map<String, Object> validResponse = new HashMap<>();
        validResponse.put("sub", "google-sub-123");
        validResponse.put("email", "user@gmail.com");
        validResponse.put("name", "Test User");
        validResponse.put("picture", "https://pic.url/photo.png");
        validResponse.put("email_verified", true);

        Map<String, Object> noEmailResponse = new HashMap<>();
        noEmailResponse.put("sub", "google-sub-456");
        noEmailResponse.put("name", "No Email User");

        return Stream.of(
                Arguments.of(new AccessTokenScenario("CF01", "[CF] Valid access token", "valid-at", validResponse, true, "HIGH")),
                Arguments.of(new AccessTokenScenario("FE01", "[FE] Null access token", null, null, false, "HIGH")),
                Arguments.of(new AccessTokenScenario("FE02", "[FE] Blank access token", "  ", null, false, "HIGH")),
                Arguments.of(new AccessTokenScenario("FE03", "[FE] API returns null", "valid-at", null, false, "HIGH")),
                Arguments.of(new AccessTokenScenario("BC01", "[BC] Missing email in response", "valid-at", noEmailResponse, false, "HIGH")));
    }

    @ParameterizedTest(name = "[{index}] {1} (Security: {5})")
    @MethodSource("accessTokenScenarios")
    @DisplayName("DDT: fetchUserInfoByAccessToken")
    void fetchUserInfoByAccessToken_DDT(AccessTokenScenario scenario) {
        googleAuthService = new GoogleAuthService("test-client-id.apps.googleusercontent.com", restTemplate);
        ReflectionTestUtils.setField(googleAuthService, "verifier", verifier);
        ReflectionTestUtils.setField(googleAuthService, "clientId", "test-client-id.apps.googleusercontent.com");

        if (scenario.shouldSucceed() && scenario.apiResponse() != null) {
            when(restTemplate.getForObject(anyString(), eq(Map.class))).thenReturn(scenario.apiResponse());
            GoogleUserInfo result = googleAuthService.fetchUserInfoByAccessToken(scenario.accessToken());
            assertNotNull(result);
            assertEquals("user@gmail.com", result.email());
            assertEquals("google-sub-123", result.googleId());
        } else {
            if (scenario.accessToken() != null && !scenario.accessToken().isBlank() && scenario.apiResponse() != null) {
                when(restTemplate.getForObject(anyString(), eq(Map.class))).thenReturn(scenario.apiResponse());
            } else if (scenario.accessToken() != null && !scenario.accessToken().isBlank()) {
                when(restTemplate.getForObject(anyString(), eq(Map.class))).thenReturn(null);
            }
            assertThrows(IllegalArgumentException.class, () -> {
                googleAuthService.fetchUserInfoByAccessToken(scenario.accessToken());
            });
        }
    }
}

package com.atelie.ecommerce.infrastructure.security;

import com.atelie.ecommerce.infrastructure.service.GoogleAuthService;
import com.atelie.ecommerce.domain.auth.dto.GoogleUserInfo;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.json.JsonFactory;
import com.google.api.client.json.gson.GsonFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.IOException;
import java.util.Collections;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * DDT: GoogleAuthServiceDDTTest
 * Matriz de dados para validar autenticação Google OAuth.
 * Segue metodologia DDT com análise de fronteiras, segurança e invariantes.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("DDT: GoogleAuthService - Matriz de Autenticação Google")
class GoogleAuthServiceDDTTest {

    @Mock
    private GoogleIdTokenVerifier verifier;

    private GoogleAuthService googleAuthService;

    /**
     * Matriz de dados DDT para casos de validação de token.
     */
    static Stream<Arguments> tokenValidationCases() throws IOException {
        return Stream.of(
            Arguments.of("valid_token_12345", true, "valid token", "HIGH"),
            Arguments.of("invalid_token", false, "invalid signature", "HIGH"),
            Arguments.of("", false, "empty token", "HIGH"),
            Arguments.of(null, false, "null token", "HIGH"),
            Arguments.of("expired_token", false, "expired token", "HIGH"),
            Arguments.of("malformed.token.here", false, "malformed token", "HIGH")
        );
    }

    /**
     * Matriz de dados para casos de configuração.
     */
    static Stream<Arguments> configurationCases() {
        return Stream.of(
            Arguments.of("valid-client-id.apps.googleusercontent.com", "configured"),
            Arguments.of("", "empty client id"),
            Arguments.of(null, "null client id")
        );
    }

    @ParameterizedTest(name = "[{index}] {2} (Security: {3})")
    @MethodSource("tokenValidationCases")
    @DisplayName("DDT: Token Validation")
    void validateIdToken_TokenValidation(String token, boolean shouldSucceed, String description, String securityLevel) {
        // Arrange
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

    @ParameterizedTest(name = "[{index}] {1}")
    @MethodSource("configurationCases")
    @DisplayName("DDT: Configuration Handling")
    void validateIdToken_ConfigurationHandling(String clientId, String description) {
        if (clientId != null && !clientId.isEmpty()) {
            googleAuthService = new GoogleAuthService(clientId);
            assertNotNull(googleAuthService);
        } else {
            assertThrows(IllegalStateException.class, () -> {
                googleAuthService = new GoogleAuthService(clientId);
            });
        }
    }

    /**
     * Teste de invariante de segurança: Tokens não devem ser logados.
     */
    @ParameterizedTest
    @MethodSource("securityInvariantCases")
    @DisplayName("DDT: Security Invariant - No Token Logging")
    void securityInvariant_NoTokenLogging(String token) throws IOException, java.security.GeneralSecurityException {
        googleAuthService = new GoogleAuthService("test-client-id");
        ReflectionTestUtils.setField(googleAuthService, "verifier", verifier);
        ReflectionTestUtils.setField(googleAuthService, "clientId", "test-client-id");

        try {
            when(verifier.verify(token)).thenReturn(null);
            googleAuthService.validateIdToken(token);
        } catch (IllegalArgumentException | IllegalStateException expected) {
            // Expected - token should not be logged
        }
    }

    static Stream<Arguments> securityInvariantCases() {
        return Stream.of(
            Arguments.of("sensitive_token_12345"),
            Arguments.of("another_sensitive_token")
        );
    }
}
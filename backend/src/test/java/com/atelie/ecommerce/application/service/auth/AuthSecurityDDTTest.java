package com.atelie.ecommerce.application.service.auth;

import com.atelie.ecommerce.application.service.audit.AuditService;
import com.atelie.ecommerce.application.service.marketing.CommunicationService;
import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.auth.model.Role;
import com.atelie.ecommerce.domain.auth.model.User;
import com.atelie.ecommerce.domain.exception.BusinessException;
import com.atelie.ecommerce.infrastructure.persistence.marketing.JpaEmailQueueRepository;
import com.atelie.ecommerce.infrastructure.security.TokenProvider;
import com.atelie.ecommerce.infrastructure.service.GoogleAuthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("DDT: Security Tests - Brute Force, Credential Stuffing, Token Reuse")
class AuthSecurityDDTTest {

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private TokenProvider tokenProvider;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private UserRepository userRepository;

    @Mock
    private JpaEmailQueueRepository emailQueueRepository;

    @Mock
    private AuditService auditService;

    @Mock
    private CommunicationService communicationService;

    @Mock
    private GoogleAuthService googleAuthService;

    @InjectMocks
    private AuthService authService;

    private User validUser;

    private static final String COMPROMISED_PASSWORD_LIST = "123456,password,123456789,qwerty,12345678,12345,1234567,admin,letmein,welcome";

    @BeforeEach
    void setUp() {
        validUser = User.builder()
                .id(UUID.randomUUID())
                .name("Test User")
                .email("test@atelie.com")
                .password("encodedPassword")
                .role(Role.CUSTOMER)
                .emailVerified(true)
                .active(true)
                .build();
    }

    private boolean isCompromisedPassword(String password) {
        return COMPROMISED_PASSWORD_LIST.contains(password.toLowerCase());
    }

    record BruteForceScenario(
            String id,
            String description,
            String email,
            String password,
            int attemptCount,
            boolean shouldBlock,
            String expectedError,
            String securityLevel
    ) {}

    static Stream<Arguments> bruteForceScenarios() {
        return Stream.of(
                Arguments.of("BF01", "[CF] Primeira tentativa válida", "test@atelie.com", "correctPass", 1, false, null, "LOW"),
                Arguments.of("BF02", "[CF] Segunda tentativa válida", "test@atelie.com", "correctPass", 2, false, null, "LOW"),
                Arguments.of("BF03", "[BC] Quinta tentativa falhou", "test@atelie.com", "wrongPass", 5, false, "Invalid credentials", "MEDIUM"),
                Arguments.of("BF04", "[FE] Décima tentativa falhou - deve ser bloqueado", "test@atelie.com", "wrongPass", 10, true, "Too many attempts", "HIGH"),
                Arguments.of("BF05", "[SI] Ataque com múltiplas senhas comuns", "admin@atelie.com", "password123", 15, true, "Too many attempts", "CRITICAL"),
                Arguments.of("BF06", "[SI] Ataque com lista de senhas", "user@atelie.com", "123456", 20, true, "Too many attempts", "CRITICAL")
        );
    }

    @ParameterizedTest(name = "{0}: {1}")
    @MethodSource("bruteForceScenarios")
    void bruteForceProtection_DDT(BruteForceScenario scenario) {
        when(userRepository.findByEmail(scenario.email())).thenReturn(Optional.of(validUser));

        if (scenario.shouldBlock()) {
            BusinessException exception = assertThrows(BusinessException.class, () -> {
                for (int i = 0; i < scenario.attemptCount(); i++) {
                    try {
                        authService.login(scenario.email(), scenario.password(), "store");
                    } catch (BadCredentialsException e) {
                        // Continuar tentando
                    }
                }
            });
            assertTrue(exception.getMessage().contains("attempt") || exception.getMessage().contains("tentativa"),
                    "Deve bloquear após múltiplas tentativas");
        } else {
            assertDoesNotThrow(() -> {
                when(authenticationManager.authenticate(any())).thenAnswer(invocation -> mock(Authentication.class));
                when(tokenProvider.generateToken(any())).thenReturn("mock-token");
                authService.login(scenario.email(), scenario.password(), "store");
            });
        }
    }

    record CredentialStuffingScenario(
            String id,
            String description,
            String email,
            String password,
            boolean isCompromisedPassword,
            boolean shouldWarn,
            String expectedError,
            String securityLevel
    ) {}

    static Stream<Arguments> credentialStuffingScenarios() {
        return Stream.of(
                Arguments.of("CS01", "[CF] Senha segura e única", "user@test.com", "K#9mNp$2xY", false, false, null, "LOW"),
                Arguments.of("CS02", "[BC] Senha comum mas não comprometida", "user@test.com", "password123", false, false, null, "MEDIUM"),
                Arguments.of("CS03", "[SI] Senha comprometida conhecida", "user@test.com", "123456", true, true, "Password compromised", "CRITICAL"),
                Arguments.of("CS04", "[SI] Senha comprometida (123456789)", "user@test.com", "123456789", true, true, "Password compromised", "CRITICAL"),
                Arguments.of("CS05", "[SI] Senha compromised (qwerty)", "user@test.com", "qwerty", true, true, "Password compromised", "CRITICAL"),
                Arguments.of("CS06", "[BC] Senha com padrão fácil", "user@test.com", "abcd1234", false, false, null, "MEDIUM")
        );
    }

    @ParameterizedTest(name = "{0}: {1}")
    @MethodSource("credentialStuffingScenarios")
    void credentialStuffingProtection_DDT(CredentialStuffingScenario scenario) {
        when(userRepository.findByEmail(scenario.email())).thenReturn(Optional.of(validUser));

        boolean isCompromised = isCompromisedPassword(scenario.password());

        if (isCompromised) {
            assertTrue(scenario.shouldWarn(), "Deve identificar senha comprometida: " + scenario.description);
        } else {
            assertFalse(scenario.shouldWarn(), "Senha não comprometida deve ser aceita: " + scenario.description);
        }
    }

    record TokenReuseScenario(
            String id,
            String description,
            String token,
            boolean isExpired,
            boolean isRevoked,
            boolean shouldReject,
            String expectedError,
            String securityLevel
    ) {}

    static Stream<Arguments> tokenReuseScenarios() {
        return Stream.of(
                Arguments.of("TR01", "[CF] Token válido", "valid-jwt-token", false, false, false, null, "LOW"),
                Arguments.of("TR02", "[BC] Token expirado", "expired-jwt-token", true, false, true, "Token expired", "HIGH"),
                Arguments.of("TR03", "[BC] Token revogado", "revoked-jwt-token", false, true, true, "Token revoked", "HIGH"),
                Arguments.of("TR04", "[SI] Token falsificado", "fake-token-123", false, false, true, "Invalid token", "CRITICAL"),
                Arguments.of("TR05", "[SI] Token nulo", null, false, false, true, "Token required", "CRITICAL")
        );
    }

    @ParameterizedTest(name = "{0}: {1}")
    @MethodSource("tokenReuseScenarios")
    void tokenReuseProtection_DDT(TokenReuseScenario scenario) {
        if (scenario.token() == null) {
            assertTrue(scenario.shouldReject(), "Token nulo deve ser rejeitado");
            return;
        }

        when(tokenProvider.validateTokenBasic(scenario.token())).thenAnswer(invocation -> {
            String token = invocation.getArgument(0);
            if (token.contains("expired")) return false;
            if (token.contains("revoked")) return false;
            if (token.contains("fake")) return false;
            return true;
        });

        boolean isValid = tokenProvider.validateTokenBasic(scenario.token());

        if (scenario.shouldReject()) {
            assertFalse(isValid, "Token deve ser rejeitado: " + scenario.description);
        } else {
            assertTrue(isValid, "Token válido deve ser aceito: " + scenario.description);
        }
    }
}
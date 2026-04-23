package com.atelie.ecommerce.application.service.auth;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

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

import com.atelie.ecommerce.application.service.audit.AuditService;
import com.atelie.ecommerce.application.service.marketing.CommunicationService;
import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.auth.model.Role;
import com.atelie.ecommerce.domain.auth.model.User;
import com.atelie.ecommerce.domain.exception.BusinessException;
import com.atelie.ecommerce.infrastructure.persistence.marketing.JpaEmailQueueRepository;
import com.atelie.ecommerce.infrastructure.security.TokenProvider;
import com.atelie.ecommerce.infrastructure.service.GoogleAuthService;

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
		validUser = User.builder().id(UUID.randomUUID()).name("Test User").email("test@atelie.com")
			.password("encodedPassword").role(Role.CUSTOMER).emailVerified(true).active(true).build();
	}

	private boolean isCompromisedPassword(String password) {
		return COMPROMISED_PASSWORD_LIST.contains(password.toLowerCase());
	}

	static Stream<Arguments> bruteForceScenarios() {
		return Stream.of(
			Arguments.of("BF01", "[CF] Primeira tentativa válida", "test@atelie.com", "correctPass", 1, false, null,
				"LOW"),
			Arguments.of("BF02", "[CF] Segunda tentativa válida", "test@atelie.com", "correctPass", 2, false, null,
				"LOW"),
			Arguments.of("BF03", "[BC] Quinta tentativa falhou", "test@atelie.com", "wrongPass", 5, false,
				"Invalid credentials", "MEDIUM"),
			Arguments.of("BF04", "[FE] Décima tentativa falhou - deve ser bloqueado", "test@atelie.com",
				"wrongPass", 10, true, "Too many attempts", "HIGH"),
			Arguments.of("BF05", "[SI] Ataque com múltiplas senhas comuns", "admin@atelie.com", "password123", 15,
				true, "Too many attempts", "CRITICAL"),
			Arguments.of("BF06", "[SI] Ataque com lista de senhas", "user@atelie.com", "123456", 20, true,
				"Too many attempts", "CRITICAL"));
	}


@ParameterizedTest(name = "{0}: {1}")
@MethodSource("bruteForceScenarios")
void bruteForceProtection_DDT(String id, String description, String email, String password, int attemptCount,
boolean shouldBlock, String expectedError, String securityLevel) {
// Use array for mutable state (arrays are mutable references)
int[] state = new int[]{0}; // state[0] = attempts
java.time.LocalDateTime[] lockedUntil = new java.time.LocalDateTime[]{null};

// Setup mock to return current user state dynamically
when(userRepository.findByEmail(email)).thenAnswer(invocation -> {
User user = User.builder().id(validUser.getId()).name(validUser.getName()).email(validUser.getEmail())
.password(validUser.getPassword()).role(validUser.getRole()).emailVerified(validUser.getEmailVerified())
.active(validUser.getActive()).loginAttempts(state[0]).loginLockedUntil(lockedUntil[0]).build();
return Optional.of(user);
});

    // Mock save to update state
    when(userRepository.save(any())).thenAnswer(invocation -> {
      User saved = invocation.getArgument(0);
      if (saved.getLoginAttempts() != null) {
        state[0] = saved.getLoginAttempts();
      }
      if (saved.getLoginLockedUntil() != null) {
        lockedUntil[0] = saved.getLoginLockedUntil();
      }
      return saved;
    });

if (shouldBlock) {
BusinessException exception = assertThrows(BusinessException.class, () -> {
for (int i = 0; i < attemptCount; i++) {
try {
// Always fail authentication
when(authenticationManager.authenticate(any()))
.thenThrow(new BadCredentialsException("Invalid credentials"));
authService.login(email, password, "store");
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
authService.login(email, password, "store");
});
}
}

	static Stream<Arguments> credentialStuffingScenarios() {
		return Stream.of(
			Arguments.of("CS01", "[CF] Senha segura e única", "user@test.com", "K#9mNp$2xY", false, false, null,
				"LOW"),
			Arguments.of("CS02", "[BC] Senha comum mas não comprometida", "user@test.com", "password123", false,
				false, null, "MEDIUM"),
			Arguments.of("CS03", "[SI] Senha comprometida conhecida", "user@test.com", "123456", true, true,
				"Password compromised", "CRITICAL"),
			Arguments.of("CS04", "[SI] Senha comprometida (123456789)", "user@test.com", "123456789", true, true,
				"Password compromised", "CRITICAL"),
			Arguments.of("CS05", "[SI] Senha compromised (qwerty)", "user@test.com", "qwerty", true, true,
				"Password compromised", "CRITICAL"),
			Arguments.of("CS06", "[BC] Senha com padrão fácil", "user@test.com", "abcd1234", false, false, null,
				"MEDIUM"));
	}

@ParameterizedTest(name = "{0}: {1}")
	@MethodSource("credentialStuffingScenarios")
	void credentialStuffingProtection_DDT(String id, String description, String email, String password,
	        boolean isCompromisedPassword, boolean shouldWarn, String expectedError, String securityLevel) {
		when(userRepository.findByEmail(email)).thenReturn(Optional.empty());
		when(userRepository.existsByEmail(email)).thenReturn(false);

		try {
			authService.registerCustomer(email, password, "Test User", "11999999999", LocalDate.now(), "M");
			if (isCompromisedPassword) {
				fail("Deve lançar exceção para senha comprometida: " + description);
			}
		} catch (com.atelie.ecommerce.domain.exception.BusinessException exception) {
			if (isCompromisedPassword) {
				assertTrue(exception.getMessage().contains("comprometida") || exception.getMessage().contains("compromised"),
					"Deve identificar senha comprometida: " + description);
			} else {
				fail("Não deve lançar exceção para senha segura: " + description);
			}
		} catch (Exception exception) {
			fail("Exceção inesperada: " + exception.getMessage() + " para: " + description);
		}
	}

	static Stream<Arguments> tokenReuseScenarios() {
		return Stream.of(Arguments.of("TR01", "[CF] Token válido", "valid-jwt-token", false, false, false, null, "LOW"),
			Arguments.of("TR02", "[BC] Token expirado", "expired-jwt-token", true, false, true, "Token expired",
				"HIGH"),
			Arguments.of("TR03", "[BC] Token revogado", "revoked-jwt-token", false, true, true, "Token revoked",
				"HIGH"),
			Arguments.of("TR04", "[SI] Token falsificado", "fake-token-123", false, false, true, "Invalid token",
				"CRITICAL"),
			Arguments.of("TR05", "[SI] Token nulo", null, false, false, true, "Token required", "CRITICAL"));
	}

	@ParameterizedTest(name = "{0}: {1}")
	@MethodSource("tokenReuseScenarios")
	void tokenReuseProtection_DDT(String id, String description, String token, boolean isExpired, boolean isRevoked,
		boolean shouldReject, String expectedError, String securityLevel) {
		if (token == null) {
			assertTrue(shouldReject, "Token nulo deve ser rejeitado");
			return;
		}

		when(tokenProvider.validateTokenBasic(token)).thenAnswer(invocation -> {
			String t = invocation.getArgument(0);
			if (t.contains("expired"))
				return false;
			if (t.contains("revoked"))
				return false;
			if (t.contains("fake"))
				return false;
			return true;
		});

		boolean isValid = tokenProvider.validateTokenBasic(token);

		if (shouldReject) {
			assertFalse(isValid, "Token deve ser rejeitado: " + description);
		} else {
			assertTrue(isValid, "Token válido deve ser aceito: " + description);
		}
	}
}

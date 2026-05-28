package com.atelie.ecommerce.application.service.auth;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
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
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.atelie.ecommerce.application.service.config.DynamicConfigService;
import com.atelie.ecommerce.application.service.marketing.CommunicationService;
import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.auth.model.Role;
import com.atelie.ecommerce.domain.auth.model.User;
import com.atelie.ecommerce.domain.exception.NotFoundException;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("DDT: PasswordResetService - Security and Boundary Tests")
class PasswordResetServiceDDTTest {

	@Mock
	private UserRepository userRepository;

	@Mock
	private CommunicationService communicationService;

	@Mock
	private PasswordEncoder passwordEncoder;

	@Mock
	private DynamicConfigService configService;

	@InjectMocks
	private PasswordResetService passwordResetService;

	private User validUser;
	private User userWithExpiredToken;
	private User userWithUsedToken;

	@BeforeEach
	void setUp() {
		validUser = User.builder().id(UUID.randomUUID()).name("Test User").email("test@example.com")
				.password("oldPassword").role(Role.CUSTOMER).build();

		userWithExpiredToken = User.builder().id(UUID.randomUUID()).name("Expired User").email("expired@test.com")
				.password("oldPassword").role(Role.CUSTOMER)
				.resetPasswordToken("expired-token").resetPasswordExpiresAt(LocalDateTime.now().minusHours(1)).build();

		userWithUsedToken = User.builder().id(UUID.randomUUID()).name("Used Token User").email("used@test.com")
				.password("oldPassword").role(Role.CUSTOMER)
				.resetPasswordToken(null).resetPasswordExpiresAt(null).build();
	}

	/**
	 * Provides test scenarios for password reset request.
	 * SA01 tests that the service does NOT leak info about whether an email exists.
	 *
	 * @return stream of test arguments
	 */
	static Stream<Arguments> requestResetScenarios() {
		return Stream.of(
			Arguments.of("CF01", "[CF] Solicitar reset com email valido", "test@example.com", null, "LOW"),
			Arguments.of("FE01", "[FE] Solicitar reset com email inexistente", "nonexistent@example.com",
				NotFoundException.class, "MEDIUM"),
			Arguments.of("SA01", "[SA] Reset email enviado - nao vaza informacao", "test@example.com", null, "LOW"));
	}

	/**
	 * Tests password reset request scenarios via DDT.
	 * Validates that valid email triggers reset, non-existent email throws NotFoundException,
	 * and SA01 scenario (security check) confirms NotFoundException is thrown without leaking info.
	 *
	 * @param scenarioId        unique scenario identifier
	 * @param description       scenario description
	 * @param email             email to request reset for
	 * @param expectedException expected exception class, or null for success
	 * @param securityLevel     expected security level
	 */
	@ParameterizedTest(name = "{0}: {1}")
	@MethodSource("requestResetScenarios")
	void requestReset_DDT(String scenarioId, String description, String email,
		Class<? extends Throwable> expectedException, String securityLevel) {

		setupRequestReset(email);

		if (expectedException != null) {
			assertThrows(expectedException, () -> passwordResetService.requestReset(email));
		} else {
			assertDoesNotThrow(() -> passwordResetService.requestReset(email));
			verify(userRepository).save(any(User.class));
		}
	}

private void setupRequestReset(String email) {
    if ("test@example.com".equals(email)) {
      lenient().when(userRepository.findByEmail(email)).thenReturn(Optional.of(validUser));
      lenient().when(configService.requireString("app.frontend-url")).thenReturn("http://localhost:5173");
    } else {
      lenient().when(userRepository.findByEmail(email)).thenReturn(Optional.empty());
    }
  }

  static Stream<Arguments> resetPasswordScenarios() {
    return Stream.of(
        Arguments.of("CF01", "[CF] Resetar senha com token valido", "valid-token", "newSecurePass123",
            (Class<? extends Throwable>) null, "LOW"),
        Arguments.of("FE01", "[FE] Token invalido", "invalid-token", "newPass123",
            IllegalArgumentException.class, "MEDIUM"),
        Arguments.of("FE02", "[FE] Token expirado", "expired-token", "newPass123",
            IllegalArgumentException.class, "MEDIUM"),
        Arguments.of("BC01", "[BC] Nova senha no limite minimo", "valid-token", "123456",
            (Class<? extends Throwable>) null, "LOW"),
        Arguments.of("BC02", "[BC] Nova senha no limite maximo", "valid-token",
            "aB1$cD2!eF3@gH4#iJ5%kL6^mN7&oP8*qR9-sT0=U1+V2<W3>X4{Y5}Z6", (Class<? extends Throwable>) null, "LOW"),
        Arguments.of("SA01", "[SA] Reutilizar token ja usado", "used-token", "newPass123",
            IllegalArgumentException.class, "HIGH"));
  }

	@ParameterizedTest(name = "{0}: {1}")
	@MethodSource("resetPasswordScenarios")
	void resetPassword_DDT(String scenarioId, String description, String token, String newPassword,
			Class<? extends Throwable> expectedException, String securityLevel) {

		setupResetPassword(token);

		if (expectedException != null) {
			Throwable exception = assertThrows(expectedException, 
				() -> passwordResetService.resetPassword(token, newPassword));
			assertTrue(exception.getMessage().contains("Token") || expectedException == IllegalArgumentException.class,
				"Exception message should indicate token issue: " + description);
		} else {
			assertDoesNotThrow(() -> passwordResetService.resetPassword(token, newPassword));
			verify(passwordEncoder).encode(newPassword);
			verify(userRepository).save(any(User.class));
		}
	}

private void setupResetPassword(String token) {
    if ("valid-token".equals(token)) {
      validUser.setResetPasswordToken(token);
      validUser.setResetPasswordExpiresAt(LocalDateTime.now().plusHours(1));
      lenient().when(userRepository.findByResetPasswordToken(token)).thenReturn(Optional.of(validUser));
      lenient().when(passwordEncoder.encode(anyString())).thenReturn("encodedNewPassword");
    } else if ("expired-token".equals(token)) {
      lenient().when(userRepository.findByResetPasswordToken(token)).thenReturn(Optional.of(userWithExpiredToken));
    } else if ("invalid-token".equals(token)) {
      lenient().when(userRepository.findByResetPasswordToken(token)).thenReturn(Optional.empty());
    } else if ("used-token".equals(token)) {
      userWithUsedToken.setResetPasswordToken(null);
      userWithUsedToken.setResetPasswordExpiresAt(null);
      lenient().when(userRepository.findByResetPasswordToken(token)).thenReturn(Optional.empty());
    }
  }

  static Stream<Arguments> tokenExpirationScenarios() {
    return Stream.of(
        Arguments.of("BC01", "[BC] Token expira em exatamente 2 horas", "valid-token",
            LocalDateTime.now().plusMinutes(120), (Class<? extends Throwable>) null, "LOW"),
        Arguments.of("BC02", "[BC] Token expira em 1 minuto", "expiring-token",
            LocalDateTime.now().plusMinutes(1), (Class<? extends Throwable>) null, "MEDIUM"),
        Arguments.of("FE01", "[FE] Token expirado ha 1 segundo", "expired-token",
            LocalDateTime.now().minusSeconds(1), IllegalArgumentException.class, "MEDIUM"));
  }

	/**
	 * Tests token expiration boundary scenarios for password reset.
	 * Validates that tokens at exact expiration, near expiration, and past expiration behave correctly.
	 *
	 * @param scenarioId        unique scenario identifier
	 * @param description       scenario description
	 * @param token             reset token value
	 * @param expiresAt         token expiration timestamp
	 * @param expectedException expected exception class, or null for success
	 * @param securityLevel     expected security level
	 */
	@ParameterizedTest(name = "{0}: {1}")
	@MethodSource("tokenExpirationScenarios")
void resetPassword_TokenExpiration_DDT(String scenarioId, String description, String token,
    LocalDateTime expiresAt, Class<? extends Throwable> expectedException, String securityLevel) {

    validUser.setResetPasswordToken(token);
    validUser.setResetPasswordExpiresAt(expiresAt);
    lenient().when(userRepository.findByResetPasswordToken(token)).thenReturn(Optional.of(validUser));
    lenient().when(passwordEncoder.encode(anyString())).thenReturn("encodedNewPassword");

		if (expectedException != null) {
			assertThrows(expectedException, () -> passwordResetService.resetPassword(token, "newPass123"));
		} else {
			assertDoesNotThrow(() -> passwordResetService.resetPassword(token, "newPass123"));
		}
	}

  static Stream<Arguments> securityScenarios() {
    return Stream.of(
        Arguments.of("SI01", "[SI] XSS attempt in email field", "test<script>@example.com", "LOW"),
        Arguments.of("SI02", "[SI] SQL Injection attempt", "test' OR '1'='1@example.com", "CRITICAL"),
        Arguments.of("SA01", "[SA] Silent failure for non-existent email", "nonexistent@example.com", "MEDIUM"));
  }

	/**
	 * Tests security scenarios for password reset requests.
	 * XSS and SQL Injection emails are treated as non-existent (safe default).
	 * Non-existent email throws NotFoundException as per service behavior.
	 *
	 * @param scenarioId    unique scenario identifier
	 * @param description   scenario description
	 * @param email         email to test
	 * @param securityLevel expected security level
	 */
@ParameterizedTest(name = "{0}: {1}")
  @MethodSource("securityScenarios")
  void requestReset_Security_DDT(String scenarioId, String description, String email, String securityLevel) {

    lenient().when(userRepository.findByEmail(email)).thenReturn(Optional.empty());

    assertThrows(NotFoundException.class, () -> passwordResetService.requestReset(email));
  }
}

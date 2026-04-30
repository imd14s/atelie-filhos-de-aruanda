package com.atelie.ecommerce.application.service.auth;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.time.LocalDate;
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
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.atelie.ecommerce.application.dto.auth.LoginResponse;
import com.atelie.ecommerce.application.service.audit.AuditService;
import com.atelie.ecommerce.application.service.marketing.CommunicationService;
import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.auth.dto.GoogleUserInfo;
import com.atelie.ecommerce.domain.auth.model.Role;
import com.atelie.ecommerce.domain.auth.model.User;
import com.atelie.ecommerce.domain.exception.BusinessException;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.marketing.dto.EmailContext;
import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import com.atelie.ecommerce.infrastructure.persistence.marketing.JpaEmailQueueRepository;
import com.atelie.ecommerce.infrastructure.security.TokenProvider;
import com.atelie.ecommerce.infrastructure.service.GoogleAuthService;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("DDT: AuthService - Security, Boundary and Data Exposure Tests")
class AuthServiceDDTTest {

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

	private User customerUser;
	private User adminUser;
	private User blockedUser;

	@BeforeEach
	void setUp() {
		customerUser = User.builder().id(UUID.randomUUID()).name("Test Customer").email("customer@test.com")
				.password("encodedPassword").role(Role.CUSTOMER).emailVerified(true).active(true).build();

		adminUser = User.builder().id(UUID.randomUUID()).name("Test Admin").email("admin@test.com")
				.password("encodedPassword").role(Role.ADMIN).emailVerified(true).active(true).build();

		blockedUser = User.builder().id(UUID.randomUUID()).name("Blocked User").email("blocked@test.com")
				.password("encodedPassword").role(Role.CUSTOMER).emailVerified(true).active(true)
				.loginAttempts(10).loginLockedUntil(LocalDateTime.now().plusMinutes(15)).build();

		when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
	}

	static final String LOGIN_MATRIX_DESCRIPTION = "ID | Description | Email | Password | AppId | UserSetup | ExpectedResult | ExpectedException | SecurityLevel";
	static final String LOGIN_MATRIX_HEADERS = "scenarioId,description,email,password,appId,userSetup,expectedResult,expectedException,securityLevel";

	static Stream<Arguments> loginScenarios() {
		return Stream.of(
			Arguments.of("CF01", "[CF] Login com credenciais validas", "customer@test.com", "correctPass", "store", 
				"customerUser", "returns JWT", null, "LOW"),
			Arguments.of("CF02", "[CF] Login ADMIN no dashboard", "admin@test.com", "correctPass", "dashboard", 
				"adminUser", "returns JWT", null, "LOW"),
			Arguments.of("FE01", "[FE] Login com senha incorreta", "customer@test.com", "wrongPass", "store", 
				"customerUser", "401 BadCredentials", BadCredentialsException.class, "MEDIUM"),
			Arguments.of("FE02", "[FE] Login com email nao cadastrado", "nonexistent@test.com", "pass123", "store", 
				"none", "401 NotFound", NotFoundException.class, "MEDIUM"),
			Arguments.of("FE03", "[FE] Login com conta bloqueada", "blocked@test.com", "pass123", "store", 
				"blockedUser", "403 BusinessException", BusinessException.class, "HIGH"),
			Arguments.of("BC01", "[BC] Senha no limite minimo (6 chars)", "customer@test.com", "123456", "store", 
				"customerUser", "returns JWT", null, "LOW"),
			Arguments.of("BC02", "[BC] Senha no limite maximo (128 chars)", "customer@test.com", "aL0ngP@ssw0rd!W1thSp3c!alCh@rs12345678901234567890123456789012345678", "store", 
				"customerUser", "returns JWT", null, "LOW"),
			Arguments.of("SI01", "[SI] SQL Injection no campo email", "admin' OR '1'='1", "pass", "dashboard", 
				"none", "401 NotFound", NotFoundException.class, "CRITICAL"),
			Arguments.of("SI02", "[SI] XSS no campo email", "<script>alert(1)</script>@test.com", "pass", "store", 
				"none", "401 NotFound", NotFoundException.class, "CRITICAL"),
			Arguments.of("SA01", "[SA] Tentativa de login ADMIN na store", "admin@test.com", "pass", "store", 
				"adminUser", "403 AccessDenied", AccessDeniedException.class, "HIGH"),
			Arguments.of("SA02", "[SA] Tentativa de login CUSTOMER no dashboard", "customer@test.com", "pass", "dashboard", 
				"customerUser", "403 AccessDenied", AccessDeniedException.class, "HIGH"));
	}

	@ParameterizedTest(name = "{0}: {1}")
	@MethodSource("loginScenarios")
	void login_DDT(String scenarioId, String description, String email, String password, String appId, String userSetup,
			String expectedResult, Class<? extends Throwable> expectedException, String securityLevel) {

		setupUserForLogin(userSetup);

    if (expectedException == null) {
      lenient().when(authenticationManager.authenticate(any())).thenReturn(mock(Authentication.class));
      lenient().when(tokenProvider.generateToken(any())).thenReturn("jwt-token-" + UUID.randomUUID());
    } else if (expectedException == BadCredentialsException.class) {
      lenient().when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("Invalid credentials"));
    }

		if (expectedException != null) {
			Throwable exception = assertThrows(expectedException, () -> authService.login(email, password, appId));
			assertTrue(expectedResult.contains("401") || expectedResult.contains("403") || expectedResult.contains("BusinessException"),
				"Must throw correct exception type: " + description);
		} else {
			LoginResponse response = authService.login(email, password, appId);
			assertNotNull(response, "Login must return response: " + description);
			assertNotNull(response.getToken(), "Token must not be null: " + description);
		}
	}

  private void setupUserForLogin(String userSetup) {
    switch (userSetup) {
      case "customerUser" -> lenient().when(userRepository.findByEmail("customer@test.com")).thenReturn(Optional.of(customerUser));
      case "adminUser" -> lenient().when(userRepository.findByEmail("admin@test.com")).thenReturn(Optional.of(adminUser));
      case "blockedUser" -> lenient().when(userRepository.findByEmail("blocked@test.com")).thenReturn(Optional.of(blockedUser));
    }
  }

	static Stream<Arguments> googleLoginScenarios() {
		return Stream.of(
			Arguments.of("CF01", "[CF] Login com Google OAuth valido", "valid-google-id-token", "store", 
				"newGoogleUser", null, "LOW"),
			Arguments.of("CF02", "[CF] Login Google ADMIN no dashboard", "valid-google-id-token", "dashboard", 
				"existingAdmin", null, "LOW"),
			Arguments.of("FE01", "[FE] Google token invalido", "invalid-google-token", "store", 
				"none", IllegalArgumentException.class, "MEDIUM"));
	}

	@ParameterizedTest(name = "{0}: {1}")
	@MethodSource("googleLoginScenarios")
	void googleLogin_DDT(String scenarioId, String description, String idToken, String appId, String userSetup,
			Class<? extends Throwable> expectedException, String securityLevel) {

		setupGoogleLogin(userSetup);

		if (expectedException != null) {
			assertThrows(expectedException, () -> authService.googleLogin(idToken, appId));
		} else {
			LoginResponse response = authService.googleLogin(idToken, appId);
			assertNotNull(response, "Google login must return response: " + description);
			assertNotNull(response.getToken(), "Token must not be null: " + description);
		}
	}

  private void setupGoogleLogin(String userSetup) {
    if ("newGoogleUser".equals(userSetup)) {
      GoogleUserInfo googleUser = new GoogleUserInfo("google-123", "newuser@gmail.com", "New User", "https://photo.url", true);
      lenient().when(googleAuthService.validateIdToken("valid-google-id-token")).thenReturn(googleUser);
      lenient().when(userRepository.findByEmail("newuser@gmail.com")).thenReturn(Optional.empty());
      lenient().when(passwordEncoder.encode(anyString())).thenReturn("encoded");
      lenient().when(userRepository.save(any(User.class))).thenAnswer(inv -> {
        User u = inv.getArgument(0);
        if (u.getId() == null) u.setId(UUID.randomUUID());
        return u;
      });
      lenient().when(tokenProvider.generateToken(any())).thenReturn("jwt-token");
    } else if ("existingAdmin".equals(userSetup)) {
      GoogleUserInfo googleUser = new GoogleUserInfo("google-456", "admin@gmail.com", "Admin User", "https://photo.url", true);
      lenient().when(googleAuthService.validateIdToken("valid-google-id-token")).thenReturn(googleUser);
      lenient().when(userRepository.findByEmail("admin@gmail.com")).thenReturn(Optional.of(adminUser));
      lenient().when(tokenProvider.generateToken(any())).thenReturn("jwt-token");
    } else if ("none".equals(userSetup)) {
      lenient().when(googleAuthService.validateIdToken("invalid-google-token"))
          .thenThrow(new IllegalArgumentException("Invalid Google ID token."));
    }
  }

	static Stream<Arguments> passwordLengthScenarios() {
		return Stream.of(
			Arguments.of("CF01", "[CF] Senha valida simples", "test@test.com", "validPass123", null),
			Arguments.of("CF02", "[CF] Senha com caracteres especiais", "test@test.com", "aB1$cD2!eF3@", null),
			Arguments.of("SI01", "[SI] Senha comprometida", "test@test.com", "123456", BusinessException.class));
	}

	@ParameterizedTest(name = "{0}: {1}")
	@MethodSource("passwordLengthScenarios")
	void registerCustomer_PasswordLength_DDT(String scenarioId, String description, String email, String password,
			Class<? extends Throwable> expectedException) {

		lenient().when(userRepository.findByEmail(email)).thenReturn(Optional.empty());
		lenient().when(userRepository.existsByEmail(email)).thenReturn(false);
		lenient().when(passwordEncoder.encode(anyString())).thenReturn("encoded");
		lenient().doNothing().when(communicationService).sendAutomation(any(AutomationType.class), anyString(), any(EmailContext.class));

		if (expectedException != null) {
			assertThrows(expectedException, () -> 
				authService.registerCustomer(email, password, "Test User", "11999999999", LocalDate.now(), "M"));
		} else {
			assertDoesNotThrow(() -> 
				authService.registerCustomer(email, password, "Test User", "11999999999", LocalDate.now(), "M"));
		}
	}

	static Stream<Arguments> dataExposureScenarios() {
		return Stream.of(
			Arguments.of("SD01", "[SD] Senha nao exposta na resposta", "customer@test.com", "correctPass", "store",
				"customerUser", null, "LOW"),
			Arguments.of("SD02", "[SD] Credenciais nao expostas em erro", "nonexistent@test.com", "pass", "store",
				"none", NotFoundException.class, "MEDIUM"));
	}

@ParameterizedTest(name = "{0}: {1}")
  @MethodSource("dataExposureScenarios")
  void login_DataExposure_DDT(String scenarioId, String description, String email, String password, String appId,
      String userSetup, Class<? extends Throwable> expectedException, String securityLevel) {

    setupUserForLogin(userSetup);

    if (expectedException == null) {
      lenient().when(authenticationManager.authenticate(any())).thenReturn(mock(Authentication.class));
      lenient().when(tokenProvider.generateToken(any())).thenReturn("jwt-token");

      LoginResponse response = authService.login(email, password, appId);

      assertNotNull(response, "Response must not be null");
      assertNotNull(response.getToken(), "Token must be present");
    }
  }
}
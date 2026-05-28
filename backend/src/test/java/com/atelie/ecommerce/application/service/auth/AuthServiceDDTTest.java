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
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.atelie.ecommerce.application.dto.auth.GoogleLoginRequest;
import com.atelie.ecommerce.application.dto.auth.LoginResponse;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.audit.AuditService;
import com.atelie.ecommerce.application.service.marketing.CommunicationService;
import com.atelie.ecommerce.domain.audit.model.AuditAction;
import com.atelie.ecommerce.domain.audit.model.AuditResource;
import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.auth.dto.GoogleUserInfo;
import com.atelie.ecommerce.domain.auth.model.Role;
import com.atelie.ecommerce.domain.auth.model.User;
import com.atelie.ecommerce.domain.exception.BusinessException;
import com.atelie.ecommerce.domain.exception.ConflictException;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.infrastructure.persistence.marketing.JpaEmailQueueRepository;
import com.atelie.ecommerce.infrastructure.security.TokenProvider;
import com.atelie.ecommerce.infrastructure.service.GoogleAuthService;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("DDT: AuthService - Consolidated Suite (Security, Business, Edge Cases)")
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
	private User employeeUser;
	private User blockedUser;
	private User unverifiedUser;

	@BeforeEach
	void setUp() {
		customerUser = User.builder().id(UUID.randomUUID()).name("Test Customer").email("customer@test.com")
				.password("encodedPassword").role(Role.CUSTOMER).emailVerified(true).active(true).build();

		adminUser = User.builder().id(UUID.randomUUID()).name("Test Admin").email("admin@test.com")
				.password("encodedPassword").role(Role.ADMIN).emailVerified(true).active(true).build();

		employeeUser = User.builder().id(UUID.randomUUID()).name("Test Employee").email("emp@test.com")
				.password("encodedPassword").role(Role.EMPLOYEE).emailVerified(true).active(true).build();

		blockedUser = User.builder().id(UUID.randomUUID()).name("Blocked User").email("blocked@test.com")
				.password("encodedPassword").role(Role.CUSTOMER).emailVerified(true).active(true).loginAttempts(10)
				.loginLockedUntil(LocalDateTime.now().plusMinutes(15)).build();

		unverifiedUser = User.builder().id(UUID.randomUUID()).name("Unverified").email("unverified@test.com")
				.password("encodedPassword").role(Role.CUSTOMER).emailVerified(false).active(true).build();

		when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
			User u = invocation.getArgument(0);
			if (u.getId() == null) {
				// Use reflection or a setter if accessible. 
				// Since we are using manual POJOs, we should have setId.
				u.setId(UUID.randomUUID());
			}
			return u;
		});
	}

	// --- LOGIN SCENARIOS ---

	private record LoginScenario(String id, String description, String email, String password, String appId,
			String userSetup, Class<? extends Throwable> expectedException) {
	}

	static Stream<Arguments> loginScenarios() {
		return Stream.of(
				Arguments.of(new LoginScenario("CF01", "[CF] Login Store Sucesso", "customer@test.com", "pass", "store",
						"customer", null)),
				Arguments.of(new LoginScenario("CF02", "[CF] Login Admin Sucesso", "admin@test.com", "pass", "dashboard",
						"admin", null)),
				Arguments.of(new LoginScenario("CF03", "[CF] Login Employee Sucesso", "emp@test.com", "pass",
						"dashboard", "employee", null)),
				Arguments.of(new LoginScenario("FE01", "[FE] Senha incorreta", "customer@test.com", "wrong", "store",
						"customer", BadCredentialsException.class)),
				Arguments.of(new LoginScenario("FE02", "[FE] Email nao cadastrado", "none@test.com", "pass", "store",
						"none", BadCredentialsException.class)),
				Arguments.of(new LoginScenario("FE03", "[FE] Email nao verificado", "unverified@test.com", "pass",
						"store", "unverified", BusinessException.class)),
				Arguments.of(new LoginScenario("FE04", "[FE] Conta bloqueada", "blocked@test.com", "pass", "store",
						"blocked", BusinessException.class)),
				Arguments.of(new LoginScenario("SA01", "[SA] Admin na Store negado", "admin@test.com", "pass", "store",
						"admin", AccessDeniedException.class)),
				Arguments.of(new LoginScenario("SA02", "[SA] Customer no Dashboard negado", "customer@test.com", "pass",
						"dashboard", "customer", AccessDeniedException.class)),
				Arguments.of(new LoginScenario("SI01", "[SI] SQL Injection", "admin' OR '1'='1", "pass", "dashboard",
						"none", BadCredentialsException.class)),
				Arguments.of(new LoginScenario("SI02", "[SI] XSS", "<script>alert(1)</script>", "pass", "store",
						"none", BadCredentialsException.class)),
				Arguments.of(new LoginScenario("BC01", "[BC] Senha limite minimo", "customer@test.com", "123456",
						"store", "customer", null)),
				Arguments.of(new LoginScenario("BC02", "[BC] Senha limite maximo", "customer@test.com", "a".repeat(128),
						"store", "customer", null)));
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("loginScenarios")
	void login_DDT(LoginScenario scenario) {
		setupUserForLogin(scenario.userSetup());

		if (scenario.expectedException() == null) {
			when(authenticationManager.authenticate(any())).thenReturn(mock(Authentication.class));
			when(tokenProvider.generateToken(any())).thenReturn("jwt-token");
		} else if (scenario.expectedException() == BadCredentialsException.class) {
			when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("Invalid"));
		}

		if (scenario.expectedException() != null) {
			assertThrows(scenario.expectedException(),
					() -> authService.login(scenario.email(), scenario.password(), scenario.appId()));
		} else {
			LoginResponse response = authService.login(scenario.email(), scenario.password(), scenario.appId());
			assertNotNull(response);
			assertNotNull(response.getToken());
			verify(auditService).log(eq(AuditAction.LOGIN), eq(AuditResource.USER), eq(scenario.email()), anyString(),
					any());
		}
	}

	private void setupUserForLogin(String setup) {
		switch (setup) {
		case "customer" -> when(userRepository.findByEmail("customer@test.com")).thenReturn(Optional.of(customerUser));
		case "admin" -> when(userRepository.findByEmail("admin@test.com")).thenReturn(Optional.of(adminUser));
		case "employee" -> when(userRepository.findByEmail("emp@test.com")).thenReturn(Optional.of(employeeUser));
		case "blocked" -> when(userRepository.findByEmail("blocked@test.com")).thenReturn(Optional.of(blockedUser));
		case "unverified" ->
			when(userRepository.findByEmail("unverified@test.com")).thenReturn(Optional.of(unverifiedUser));
		case "none" -> when(userRepository.findByEmail(anyString())).thenReturn(Optional.empty());
		}
	}

	// --- GOOGLE LOGIN SCENARIOS ---

	private record GoogleLoginScenario(String id, String description, String idToken, String appId, String userSetup,
			Class<? extends Throwable> expectedException) {
	}

	static Stream<Arguments> googleLoginScenarios() {
		return Stream.of(
				Arguments.of(new GoogleLoginScenario("CF01", "[CF] Novo usuario", "valid-token", "store", "new", null)),
				Arguments.of(new GoogleLoginScenario("CF02", "[CF] Admin existente", "valid-token", "dashboard",
						"existingAdmin", null)),
				Arguments.of(new GoogleLoginScenario("CF03", "[CF] Usuario existente sem alteracao", "valid-token",
						"store", "existingCustomer", null)),
				Arguments.of(new GoogleLoginScenario("FE01", "[FE] Token invalido", "invalid-token", "store", "none",
						IllegalArgumentException.class)),
				Arguments.of(new GoogleLoginScenario("SA01", "[SA] Admin na Store", "valid-token", "store",
						"existingAdmin", AccessDeniedException.class)),
				Arguments.of(new GoogleLoginScenario("SA02", "[SA] Customer no Dashboard", "valid-token", "dashboard",
						"existingCustomer", AccessDeniedException.class)),
				Arguments.of(new GoogleLoginScenario("BC01", "[BC] Email em branco", "valid-token", "store", "blankEmail",
						IllegalArgumentException.class)));
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("googleLoginScenarios")
	void googleLogin_DDT(GoogleLoginScenario scenario) {
		setupGoogleLogin(scenario.userSetup(), scenario.idToken());

		if (scenario.expectedException() != null) {
			assertThrows(scenario.expectedException(), () -> authService.googleLogin(scenario.idToken(), scenario.appId()));
		} else {
			LoginResponse response = authService.googleLogin(scenario.idToken(), scenario.appId());
			assertNotNull(response);
			assertNotNull(response.getToken());
		}
	}

	private void setupGoogleLogin(String setup, String token) {
		if ("none".equals(setup)) {
			when(googleAuthService.validateIdToken(token)).thenThrow(new IllegalArgumentException("Invalid"));
			return;
		}

		GoogleUserInfo info = new GoogleUserInfo("google-id", "test@gmail.com", "Google User", null, true);
		if ("blankEmail".equals(setup)) {
			info = new GoogleUserInfo("google-id", "", "Google User", null, true);
		}
		
		when(googleAuthService.validateIdToken(token)).thenReturn(info);
		when(tokenProvider.generateToken(any())).thenReturn("jwt");

		switch (setup) {
		case "new" -> {
			when(userRepository.findByEmail("test@gmail.com")).thenReturn(Optional.empty());
			when(passwordEncoder.encode(anyString())).thenReturn("encoded");
		}
		case "existingAdmin" -> when(userRepository.findByEmail("test@gmail.com")).thenReturn(Optional.of(adminUser));
		case "existingCustomer" ->
			when(userRepository.findByEmail("test@gmail.com")).thenReturn(Optional.of(customerUser));
		}
	}

    // --- GOOGLE LOGIN WITH REQUEST DTO SCENARIOS ---

    private record GoogleLoginRequestScenario(String id, String description, String accessToken, String idToken, String email, String appId, String userSetup, Class<? extends Throwable> expectedException) {
    }

    static Stream<Arguments> googleLoginRequestScenarios() {
        return Stream.of(
                Arguments.of(new GoogleLoginRequestScenario("CF01", "[CF] Novo usuario via accessToken", "valid-at", null, "test@gmail.com", "store", "new", null)),
                Arguments.of(new GoogleLoginRequestScenario("CF02", "[CF] Usuario existente via accessToken", "valid-at", null, "test@gmail.com", "store", "existingCustomer", null)),
                Arguments.of(new GoogleLoginRequestScenario("CF03", "[CF] Fallback idToken", null, "valid-idt", "test@gmail.com", "store", "new", null)),
                Arguments.of(new GoogleLoginRequestScenario("FE01", "[FE] Nenhum token fornecido", null, null, "test@gmail.com", "store", "none", IllegalArgumentException.class)),
                Arguments.of(new GoogleLoginRequestScenario("FE02", "[FE] AccessToken invalido", "bad-at", null, "test@gmail.com", "store", "none", IllegalArgumentException.class)),
                Arguments.of(new GoogleLoginRequestScenario("SA01", "[SA] Admin na Store via accessToken", "valid-at", null, "test@gmail.com", "store", "existingAdmin", AccessDeniedException.class)),
                Arguments.of(new GoogleLoginRequestScenario("BC01", "[BC] Email em branco no accessToken", "valid-at", null, "", "store", "blankEmail", IllegalArgumentException.class)));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("googleLoginRequestScenarios")
    void googleLogin_RequestDTODDT(GoogleLoginRequestScenario scenario) {
        setupGoogleLoginRequest(scenario.userSetup(), scenario.accessToken(), scenario.idToken());

        GoogleLoginRequest request = new GoogleLoginRequest();
        request.setAccessToken(scenario.accessToken());
        request.setIdToken(scenario.idToken());
        request.setEmail(scenario.email());
        request.setName("Google User");
        request.setGoogleId("google-id");

        if (scenario.expectedException() != null) {
            assertThrows(scenario.expectedException(), () -> authService.googleLogin(request, scenario.appId()));
        } else {
            LoginResponse response = authService.googleLogin(request, scenario.appId());
            assertNotNull(response);
            assertNotNull(response.getToken());
        }
    }

    private void setupGoogleLoginRequest(String setup, String accessToken, String idToken) {
        if ("none".equals(setup)) {
            if (accessToken != null && !accessToken.isBlank()) {
                when(googleAuthService.fetchUserInfoByAccessToken(accessToken)).thenThrow(new IllegalArgumentException("Invalid"));
            }
            if (idToken != null && !idToken.isBlank()) {
                when(googleAuthService.validateIdToken(idToken)).thenThrow(new IllegalArgumentException("Invalid"));
            }
            return;
        }

        GoogleUserInfo info = new GoogleUserInfo("google-id", "test@gmail.com", "Google User", null, true);
        if ("blankEmail".equals(setup)) {
            info = new GoogleUserInfo("google-id", "", "Google User", null, true);
        }

        if (accessToken != null && !accessToken.isBlank()) {
            when(googleAuthService.fetchUserInfoByAccessToken(accessToken)).thenReturn(info);
        }
        if (idToken != null && !idToken.isBlank()) {
            when(googleAuthService.validateIdToken(idToken)).thenReturn(info);
        }
        when(tokenProvider.generateToken(any())).thenReturn("jwt");

        switch (setup) {
            case "new" -> {
                when(userRepository.findByEmail("test@gmail.com")).thenReturn(Optional.empty());
                when(passwordEncoder.encode(anyString())).thenReturn("encoded");
            }
            case "existingAdmin" -> when(userRepository.findByEmail("test@gmail.com")).thenReturn(Optional.of(adminUser));
            case "existingCustomer" -> when(userRepository.findByEmail("test@gmail.com")).thenReturn(Optional.of(customerUser));
        }
    }

    // --- REGISTRATION SCENARIOS ---

	private record RegisterScenario(String id, String description, String email, String password, String name,
			String role, boolean userExists, boolean isVerified, boolean isCooldown, Class<? extends Throwable> expectedException) {
	}

	static Stream<Arguments> registerScenarios() {
		return Stream.of(
				Arguments.of(new RegisterScenario("CF01", "[CF] Registro simples", "new@test.com", "pass123", "Name",
						null, false, false, false, null)),
				Arguments.of(new RegisterScenario("CF02", "[CF] Admin registra Employee", "emp@test.com", "pass123",
						"Name", "EMPLOYEE", false, false, false, null)),
				Arguments.of(new RegisterScenario("CF03", "[CF] Registro sem nome", "new2@test.com", "pass123", null,
						null, false, false, false, null)),
				Arguments.of(new RegisterScenario("FE01", "[FE] Email em uso", "existing@test.com", "pass123", "Name",
						null, true, true, false, ConflictException.class)),
				Arguments.of(new RegisterScenario("FE02", "[FE] Reenvio nao verificado", "existing@test.com", "pass123",
						"Name", null, true, false, false, null)),
				Arguments.of(new RegisterScenario("FE03", "[FE] Cooldown de 1 minuto", "existing@test.com", "pass123",
						"Name", null, true, false, true, BusinessException.class)));
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("registerScenarios")
	void register_DDT(RegisterScenario scenario) {
		if (scenario.userExists()) {
			User existing = User.builder()
					.email(scenario.email())
					.emailVerified(scenario.isVerified())
					.verificationSentAt(scenario.isCooldown() ? LocalDateTime.now() : null)
					.build();
			when(userRepository.findByEmail(scenario.email())).thenReturn(Optional.of(existing));
			if (scenario.isVerified()) {
				when(userRepository.existsByEmail(scenario.email())).thenReturn(true);
			}
		} else {
			when(userRepository.findByEmail(scenario.email())).thenReturn(Optional.empty());
			when(userRepository.existsByEmail(scenario.email())).thenReturn(false);
		}

		when(passwordEncoder.encode(anyString())).thenReturn("encoded");

		UserPrincipal principal = scenario.role() != null ? UserPrincipal.create(adminUser) : null;

		if (scenario.expectedException() != null) {
			assertThrows(scenario.expectedException(), () -> authService.register(scenario.email(), scenario.password(),
					scenario.name(), scenario.role(), null, null, null, principal));
		} else {
			authService.register(scenario.email(), scenario.password(), scenario.name(), scenario.role(), null, null,
					null, principal);
			verify(userRepository, atLeastOnce()).save(any(User.class));
		}
	}

	// --- VERIFICATION SCENARIOS ---

	private record VerifyScenario(String id, String description, String email, String code, boolean userFound,
			String userCode, Class<? extends Throwable> expectedException) {
	}

	static Stream<Arguments> verifyScenarios() {
		return Stream.of(
				Arguments.of(new VerifyScenario("CF01", "[CF] Verificacao sucesso", "v@t.com", "123456", true, "123456",
						null)),
				Arguments.of(new VerifyScenario("FE01", "[FE] Codigo incorreto", "v@t.com", "000000", true, "123456",
						IllegalArgumentException.class)),
				Arguments.of(new VerifyScenario("FE02", "[FE] Usuario nao encontrado", "none@t.com", "123456", false,
						null, NotFoundException.class)));
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("verifyScenarios")
	void verify_DDT(VerifyScenario scenario) {
		if (scenario.userFound()) {
			User user = User.builder().email(scenario.email()).verificationCode(scenario.userCode()).build();
			when(userRepository.findByEmail(scenario.email())).thenReturn(Optional.of(user));
		} else {
			when(userRepository.findByEmail(scenario.email())).thenReturn(Optional.empty());
		}

		if (scenario.expectedException() != null) {
			assertThrows(scenario.expectedException(), () -> authService.verifyCustomer(scenario.email(), scenario.code()));
		} else {
			String result = authService.verifyCustomer(scenario.email(), scenario.code());
			assertNotNull(result);
		}
	}

	// --- CREATE EMPLOYEE SCENARIOS ---

	private record EmployeeScenario(String id, String description, Role principalRole, String roleStr, boolean conflict,
			Class<? extends Throwable> expectedException) {
	}

	static Stream<Arguments> employeeScenarios() {
		return Stream.of(
				Arguments.of(new EmployeeScenario("CF01", "[CF] Admin cria Employee", Role.ADMIN, "EMPLOYEE", false, null)),
				Arguments.of(new EmployeeScenario("CF02", "[CF] Admin cria Admin", Role.ADMIN, "ADMIN", false, null)),
				Arguments.of(new EmployeeScenario("SA01", "[SA] Customer tenta criar", Role.CUSTOMER, "EMPLOYEE", false,
						AccessDeniedException.class)),
				Arguments.of(new EmployeeScenario("FE01", "[FE] Conflito email", Role.ADMIN, "EMPLOYEE", true,
						ConflictException.class)));
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("employeeScenarios")
	void createEmployee_DDT(EmployeeScenario scenario) {
		UserPrincipal principal = UserPrincipal.create(UUID.randomUUID().toString(), "P", "p@t.com", "pass",
				java.util.Collections.singletonList(new SimpleGrantedAuthority("ROLE_" + scenario.principalRole().name())),
				true);

		if (scenario.conflict()) {
			when(userRepository.findByEmail(anyString())).thenReturn(Optional.of(customerUser));
		} else {
			when(userRepository.findByEmail(anyString())).thenReturn(Optional.empty());
		}

		if (scenario.expectedException() != null) {
			assertThrows(scenario.expectedException(), () -> authService.createEmployee("Name", "new@t.com", "pass",
					scenario.roleStr(), null, null, null, principal));
		} else {
			authService.createEmployee("Name", "new@t.com", "pass", scenario.roleStr(), null, null, null, principal);
			verify(userRepository).save(any(User.class));
		}
	}
}

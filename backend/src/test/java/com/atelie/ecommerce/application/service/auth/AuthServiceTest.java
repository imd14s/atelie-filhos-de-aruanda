package com.atelie.ecommerce.application.service.auth;

import com.atelie.ecommerce.application.dto.auth.LoginRequest;
import com.atelie.ecommerce.application.dto.auth.LoginResponse;
import com.atelie.ecommerce.application.dto.auth.RegisterRequest;
import com.atelie.ecommerce.application.dto.auth.VerifyRequest;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.audit.AuditService;
import com.atelie.ecommerce.application.service.marketing.CommunicationService;
import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.auth.model.Role;
import com.atelie.ecommerce.domain.auth.model.User;
import com.atelie.ecommerce.domain.auth.dto.GoogleUserInfo;
import com.atelie.ecommerce.domain.exception.BusinessException;
import com.atelie.ecommerce.domain.exception.ConflictException;
import com.atelie.ecommerce.domain.exception.NotFoundException;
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
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.Authentication;

import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * 🕵️ Análise de Fronteiras, Mutações e Ameaças (AuthService)
 * 
 * A autenticação é o portão de entrada do sistema. 
 * Fronteiras: 
 * - Roles (ADMIN vs CUSTOMER) vs App-ID (Dashboard vs Store).
 * - Estado da conta (emailVerified, active).
 * Ameaças:
 * - Brute force (mitigado por RateLimit no Controller, mas validado via falhas de domínio aqui).
 * - SQL Injection/XSS (Inputs devem ser tratados como literais na JPA/Security).
 * - Privilege Escalation (Login admin em app de cliente e vice-versa).
 */
@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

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

    private RegisterRequest registerRequest;

    @BeforeEach
    void setUp() {
        registerRequest = new RegisterRequest();
        registerRequest.setName("João Silva");
        registerRequest.setEmail("joao@example.com");
        registerRequest.setPassword("password123");
        registerRequest.setCellphone("123456789");
    }

    @DisplayName("DDT: Validação de Login - Matriz de Resiliência e Segurança")
    @ParameterizedTest(name = "{0}: login({1}) no app {2} deve resultar em {3}")
    @MethodSource("provideLoginTestCases")
    void login_DDT(String scenarioId, String email, String password, String appId, 
                   Integer expectedStatus, Class<? extends Throwable> expectedException, 
                   String securityLevel) {
        
        // Arrange
        LoginRequest request = new LoginRequest(email, password);
        User user = null;

        if (expectedException != NotFoundException.class) {
            Role role = (scenarioId.contains("Admin") || email.contains("admin")) ? Role.ADMIN : Role.CUSTOMER;
            user = User.builder()
                .id(UUID.randomUUID())
                .name("Test User")
                .email(email)
                .password("encodedPassword")
                .role(role)
                .emailVerified(!scenarioId.contains("NonVerified"))
                .active(true)
                .build();
            when(userRepository.findByEmail(email)).thenReturn(Optional.of(user));
        } else {
            when(userRepository.findByEmail(email)).thenReturn(Optional.empty());
        }

        if (expectedException == BadCredentialsException.class) {
            when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("Invalid credentials"));
        } else if (expectedException == null) {
            Authentication auth = mock(Authentication.class);
            when(authenticationManager.authenticate(any())).thenReturn(auth);
            when(tokenProvider.generateToken(any())).thenReturn("mock-token");
        }

// Act & Assert
        if (expectedException != null) {
                assertThrows(expectedException, () -> authService.login(email, password, appId));
        } else {
                LoginResponse response = authService.login(email, password, appId);
                assertNotNull(response);
                assertEquals("mock-token", response.getToken());
                assertEquals(email, response.getEmail());
        }
    }

    private static Stream<Arguments> provideLoginTestCases() {
        return Stream.of(
            // ID | Email | Password | AppId | ExpectedStatus | ExpectedException | SecurityLevel
            Arguments.of("T01-Admin-Success", "admin@atelie.com", "pass123", "dashboard", 200, null, "LOW"),
            Arguments.of("T02-Customer-Success", "user@test.com", "pass123", "store", 200, null, "LOW"),
            Arguments.of("T03-WrongPassword", "admin@atelie.com", "wrong", "dashboard", 401, BadCredentialsException.class, "MEDIUM"),
            Arguments.of("T04-UserNotFound", "none@test.com", "pass", "store", 401, NotFoundException.class, "MEDIUM"),
            Arguments.of("T05-NonVerifiedEmail", "user@test.com", "pass", "store", 400, BusinessException.class, "HIGH"),
            Arguments.of("T06-StoreAccessDeniedToAdmin", "admin@atelie.com", "pass", "store", 403, AccessDeniedException.class, "HIGH"),
            Arguments.of("T07-DashboardAccessDeniedToUser", "user@test.com", "pass", "dashboard", 403, AccessDeniedException.class, "HIGH"),
            Arguments.of("T08-SQLInjectionAttempt", "admin' OR '1'='1", "pass", "dashboard", 401, NotFoundException.class, "CRITICAL"),
            Arguments.of("T09-XSSAttempt", "<script>alert(1)</script>", "pass", "store", 401, NotFoundException.class, "CRITICAL")
        );
    }

    @DisplayName("DDT: Registro de Cliente - Matriz de Integridade")
    @ParameterizedTest(name = "{0}: register({1}) deve resultar em {2}")
    @MethodSource("provideRegistrationTestCases")
    void registerCustomer_DDT(String scenario, String email, Class<? extends Throwable> expectedException) {
        // Arrange
        RegisterRequest request = new RegisterRequest();
        request.setName("João Silva");
        request.setEmail(email);
        request.setPassword("password123");

        if (expectedException == ConflictException.class) {
            when(userRepository.findByEmail(email)).thenReturn(Optional.of(User.builder().email(email).emailVerified(true).build()));
        } else {
            when(userRepository.findByEmail(email)).thenReturn(Optional.empty());
            when(userRepository.existsByEmail(email)).thenReturn(false);
            when(passwordEncoder.encode(anyString())).thenReturn("encodedPassword");
        }

// Act & Assert
        if (expectedException != null) {
                assertThrows(expectedException, () -> authService.registerCustomer(email, "password123", "João Silva", null, null, null));
        } else {
                authService.registerCustomer(email, "password123", "João Silva", null, null, null);
                verify(userRepository).save(any(User.class));
        }
    }

    private static Stream<Arguments> provideRegistrationTestCases() {
        return Stream.of(
            Arguments.of("CF-Sucesso", "novo@test.com", null),
            Arguments.of("FE-EmailEmUso", "jaexiste@test.com", ConflictException.class)
        );
    }

    @DisplayName("DDT: Verificação de Conta - Matriz de Validação")
    @ParameterizedTest(name = "{0}: verify({1}, {2}) deve resultar em {3}")
    @MethodSource("provideVerificationTestCases")
    void verifyCustomer_DDT(String scenario, String email, String code, String expectedResult, Class<? extends Throwable> expectedException) {
        // Arrange
        VerifyRequest request = new VerifyRequest(email, code);
        User user = User.builder().email(email).verificationCode("123456").build();

        if (expectedException == NotFoundException.class) {
            when(userRepository.findByEmail(email)).thenReturn(Optional.empty());
        } else {
            when(userRepository.findByEmail(email)).thenReturn(Optional.of(user));
        }

// Act & Assert
        if (expectedException != null) {
                assertThrows(expectedException, () -> authService.verifyCustomer(email, code));
        } else {
                String result = authService.verifyCustomer(email, code);
                assertEquals(expectedResult, result);
                if (scenario.contains("Sucesso")) {
                        assertTrue(user.getEmailVerified());
                }
        }
    }

    private static Stream<Arguments> provideVerificationTestCases() {
        return Stream.of(
            Arguments.of("CF-Sucesso", "joao@example.com", "123456", "Conta verificada com sucesso.", null),
            Arguments.of("FE-CodigoIncorreto", "joao@example.com", "000000", null, IllegalArgumentException.class),
            Arguments.of("FE-UsuarioNaoEncontrado", "naoeu@test.com", "123456", null, NotFoundException.class)
        );
    }

    @DisplayName("DDT: Criação de Funcionário (Admin) - Matriz de Permissão")
    @ParameterizedTest(name = "{0}: createEmployee para {1} deve resultar em {2}")
    @MethodSource("provideCreateEmployeeTestCases")
    void createEmployee_DDT(String scenario, String employeeEmail, Role principalRole, Class<? extends Throwable> expectedException) {
        // Arrange
        com.atelie.ecommerce.application.dto.admin.CreateUserDTO request = new com.atelie.ecommerce.application.dto.admin.CreateUserDTO();
        request.setName("Novo Func");
        request.setEmail(employeeEmail);
        request.setRole("EMPLOYEE");

        UserPrincipal principal = UserPrincipal.create(
                UUID.randomUUID().toString(), "Principal", "principal@test.com", null,
                java.util.Collections.singletonList(new SimpleGrantedAuthority("ROLE_" + principalRole.name())), false
        );

        if (expectedException == null) {
            when(userRepository.findByEmail(employeeEmail)).thenReturn(Optional.empty());
            when(passwordEncoder.encode(any())).thenReturn("encoded");
        }

// Act & Assert
        if (expectedException != null) {
                assertThrows(expectedException, () -> authService.createEmployee("Novo Func", employeeEmail, "password123", "EMPLOYEE", null, null, null, principal));
        } else {
                authService.createEmployee("Novo Func", employeeEmail, "password123", "EMPLOYEE", null, null, null, principal);
            verify(userRepository).save(any(User.class));
        }
    }

    private static Stream<Arguments> provideCreateEmployeeTestCases() {
        return Stream.of(
            Arguments.of("CF-SucessoAdmin", "emp@test.com", Role.ADMIN, null),
            Arguments.of("SA-CustomerNegado", "emp@test.com", Role.CUSTOMER, AccessDeniedException.class)
        );
    }

    @DisplayName("DDT: Google Login - Validação de Segurança com idToken")
    @ParameterizedTest(name = "{0}: googleLogin deve resultar em {1}")
    @MethodSource("provideGoogleLoginTestCases")
    void googleLogin_DDT(String scenario, String idToken, Class<? extends Throwable> expectedException) {
        if (expectedException == null) {
            GoogleUserInfo googleUser = new GoogleUserInfo("google-123", "user@gmail.com", "João Silva", "https://picture.url", true);
            when(googleAuthService.validateIdToken(idToken)).thenReturn(googleUser);
            when(userRepository.findByEmail("user@gmail.com")).thenReturn(Optional.empty());
            when(passwordEncoder.encode(anyString())).thenReturn("encoded");
            when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
                User u = invocation.getArgument(0);
                if (u.getId() == null) u.setId(UUID.randomUUID());
                return u;
            });
            when(tokenProvider.generateToken(any())).thenReturn("mock-jwt-token");
        } else if (expectedException == IllegalArgumentException.class) {
            when(googleAuthService.validateIdToken(idToken)).thenThrow(new IllegalArgumentException("Invalid Google ID token."));
        }

        if (expectedException != null) {
            assertThrows(expectedException, () -> authService.googleLogin(idToken, "store"));
        } else {
            LoginResponse response = authService.googleLogin(idToken, "store");
            assertNotNull(response);
            assertEquals("mock-jwt-token", response.getToken());
            verify(googleAuthService).validateIdToken(idToken);
        }
    }

    private static Stream<Arguments> provideGoogleLoginTestCases() {
        return Stream.of(
            Arguments.of("CF-Sucesso", "valid-id-token", null),
            Arguments.of("FE-TokenInvalido", "invalid-token", IllegalArgumentException.class)
        );
    }
}

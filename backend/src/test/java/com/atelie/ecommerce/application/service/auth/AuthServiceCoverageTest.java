package com.atelie.ecommerce.application.service.auth;

import com.atelie.ecommerce.application.dto.auth.GoogleLoginRequest;
import com.atelie.ecommerce.application.dto.auth.LoginRequest;
import com.atelie.ecommerce.application.dto.auth.LoginResponse;
import com.atelie.ecommerce.application.dto.auth.RegisterRequest;
import com.atelie.ecommerce.application.dto.auth.VerifyRequest;
import com.atelie.ecommerce.application.dto.admin.CreateUserDTO;
import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.auth.model.User;
import com.atelie.ecommerce.domain.auth.model.Role;
import com.atelie.ecommerce.infrastructure.security.TokenProvider;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.marketing.CommunicationService;
import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import com.atelie.ecommerce.domain.marketing.dto.EmailContext;
import com.atelie.ecommerce.domain.exception.BusinessException;
import com.atelie.ecommerce.domain.exception.ConflictException;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.audit.model.AuditAction;
import com.atelie.ecommerce.domain.audit.model.AuditResource;
import com.atelie.ecommerce.application.service.audit.AuditService;
import com.atelie.ecommerce.domain.auth.dto.GoogleUserInfo;
import com.atelie.ecommerce.infrastructure.service.GoogleAuthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.access.AccessDeniedException;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AuthServiceCoverageTest {

    @Mock private AuthenticationManager authenticationManager;
    @Mock private UserRepository userRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private TokenProvider tokenProvider;
    @Mock private CommunicationService communicationService;
    @Mock private AuditService auditService;
    @Mock private SecurityContext securityContext;
    @Mock private GoogleAuthService googleAuthService;

    @InjectMocks
    private AuthService authService;

    private User admin;
    private User employee;
    private User customer;

    private record LoginScenario(
            String description,
            String email,
            String password,
            String appId,
            User userObject,
            boolean authenticated,
            boolean emailVerified,
            Class<? extends Throwable> expectedException
    ) {}

    @BeforeEach
    void setUp() {
        customer = User.builder()
                .id(UUID.randomUUID())
                .name("Customer")
                .email("customer@test.com")
                .password("encoded-pass")
                .role(Role.CUSTOMER)
                .active(true)
                .emailVerified(true)
                .build();

        admin = User.builder()
                .id(UUID.randomUUID())
                .name("Admin")
                .email("admin@test.com")
                .password("encoded-pass")
                .role(Role.ADMIN)
                .active(true)
                .emailVerified(true)
                .build();

        employee = User.builder()
                .id(UUID.randomUUID())
                .name("Employee")
                .email("emp@test.com")
                .role(Role.EMPLOYEE)
                .active(true)
                .emailVerified(true)
                .build();
                
        SecurityContextHolder.clearContext();
        
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User u = invocation.getArgument(0);
            if (u.getId() == null) u.setId(UUID.randomUUID());
            return u;
        });
    }

    private static Stream<Arguments> provideLoginScenarios() {
        User defaultCustomer = User.builder().id(UUID.randomUUID()).email("customer@test.com").role(Role.CUSTOMER).active(true).emailVerified(true).build();
        User defaultAdmin = User.builder().id(UUID.randomUUID()).email("admin@test.com").role(Role.ADMIN).active(true).emailVerified(true).build();
        User defaultEmployee = User.builder().id(UUID.randomUUID()).email("emp@test.com").role(Role.EMPLOYEE).active(true).emailVerified(true).build();
        User unverifiedCustomer = User.builder().id(UUID.randomUUID()).email("unverified@test.com").role(Role.CUSTOMER).active(true).emailVerified(false).build();

        return Stream.of(
            // [CF] Caminhos Felizes
            Arguments.of(new LoginScenario("Sucesso na Loja (Store)", "customer@test.com", "pass", "store", defaultCustomer, true, true, null)),
            Arguments.of(new LoginScenario("Admin no Dashboard", "admin@test.com", "pass", "dashboard", defaultAdmin, true, true, null)),
            Arguments.of(new LoginScenario("Employee no Dashboard", "emp@test.com", "pass", "dashboard", defaultEmployee, true, true, null)),
            
            // [SA] Segurança - Access Control
            Arguments.of(new LoginScenario("Cliente no Dashboard (Forbidden)", "customer@test.com", "pass", "dashboard", defaultCustomer, true, true, AccessDeniedException.class)),
            Arguments.of(new LoginScenario("Admin na Loja (Forbidden)", "admin@test.com", "pass", "store", defaultAdmin, true, true, AccessDeniedException.class)),
            Arguments.of(new LoginScenario("App Id Inválido", "customer@test.com", "pass", "invalid", defaultCustomer, true, true, AccessDeniedException.class)),
            
            // [FE] Falhas de Domínio
            Arguments.of(new LoginScenario("Usuário Não Encontrado", "none@test.com", "pass", "store", null, false, false, NotFoundException.class)),
            Arguments.of(new LoginScenario("Email Não Verificado", "unverified@test.com", "pass", "store", unverifiedCustomer, true, false, BusinessException.class))
        );
    }

@ParameterizedTest(name = "{index} - {0}")
    @MethodSource("provideLoginScenarios")
    @DisplayName("DDT: Login em diferentes aplicações e roles")
    void login_Ddt(LoginScenario scenario) {
        if (scenario.userObject() == null) {
            when(userRepository.findByEmail(scenario.email())).thenReturn(Optional.empty());
        } else {
            when(userRepository.findByEmail(scenario.email())).thenReturn(Optional.of(scenario.userObject()));
            
            if (scenario.expectedException() == null || !scenario.expectedException().equals(NotFoundException.class)) {
                Authentication auth = mock(Authentication.class);
                when(authenticationManager.authenticate(any())).thenReturn(auth);
                when(auth.getPrincipal()).thenReturn(UserPrincipal.create(scenario.userObject()));
                when(tokenProvider.generateToken(auth)).thenReturn("jwt-token");
            }
        }

if (scenario.expectedException() != null) {
                assertThrows(scenario.expectedException(), () -> authService.login(scenario.email(), scenario.password(), scenario.appId()));
        } else {
                LoginResponse response = authService.login(scenario.email(), scenario.password(), scenario.appId());
                assertNotNull(response);
                assertEquals("jwt-token", response.getToken());
                verify(auditService).log(eq(AuditAction.LOGIN), eq(AuditResource.USER), eq(scenario.email()), anyString(), any());
        }
    }

    // --- GOOGLE LOGIN TESTS ---

    private record GoogleLoginScenario(
            String description,
            String email,
            String name,
            String picture,
            String appId,
            User existingUser,
            Class<? extends Throwable> expectedException,
            String expectedName,
            boolean expectSave
    ) {}

    private static Stream<Arguments> provideGoogleLoginScenarios() {
        User existingCustomer = User.builder().id(UUID.randomUUID()).email("customer@test.com").name("Old Name").role(Role.CUSTOMER).active(true).emailVerified(true).build();
        User existingAdmin = User.builder().id(UUID.randomUUID()).email("admin@test.com").role(Role.ADMIN).active(true).emailVerified(true).build();

        return Stream.of(
            // [CF] Caminhos Felizes
            Arguments.of(new GoogleLoginScenario("Novo Usuário na Loja", "new@test.com", "New User", null, "store", null, null, "New User", true)),
            Arguments.of(new GoogleLoginScenario("Novo Usuário sem Nome", "new2@test.com", null, null, "store", null, null, "Usuário Google", true)),
            Arguments.of(new GoogleLoginScenario("Usuário Existente sem Alteração", "customer@test.com", "Old Name", null, "store", existingCustomer, null, "Old Name", false)),
            Arguments.of(new GoogleLoginScenario("Usuário Existente com Nome Novo", "customer@test.com", "New Name", null, "store", existingCustomer, null, "New Name", true)),
            
            // [SA] Segurança - Access Control
            Arguments.of(new GoogleLoginScenario("Admin na Loja (Forbidden)", "admin@test.com", "Admin", null, "store", existingAdmin, null, null, false)),
            Arguments.of(new GoogleLoginScenario("Cliente no Dashboard (Forbidden)", "customer@test.com", "Customer", null, "dashboard", existingCustomer, null, null, false)),
            
            // [BC] Boundary Cases
            Arguments.of(new GoogleLoginScenario("Email em Branco", " ", "User", null, "store", null, IllegalArgumentException.class, null, false)),
            Arguments.of(new GoogleLoginScenario("Email Nulo", null, "User", null, "store", null, IllegalArgumentException.class, null, false))
        );
    }

    @ParameterizedTest(name = "{index} - {0}")
    @MethodSource("provideGoogleLoginScenarios")
    @DisplayName("DDT: Google Login (Novo vs Existente, Roles e Apps)")
    void googleLogin_Ddt(GoogleLoginScenario scenario) {
        GoogleLoginRequest request = new GoogleLoginRequest();
        request.setEmail(scenario.email());
        request.setName(scenario.name());
        request.setPicture(scenario.picture());

        if (scenario.existingUser() == null) {
            when(userRepository.findByEmail(anyString())).thenReturn(Optional.empty());
        } else {
            when(userRepository.findByEmail(scenario.email())).thenReturn(Optional.of(scenario.existingUser()));
        }

        when(passwordEncoder.encode(anyString())).thenReturn("encoded");
        
        if (scenario.email() != null && !scenario.email().isBlank()) {
            GoogleUserInfo googleInfo = new GoogleUserInfo(
                "google-id-123",
                scenario.email(),
                scenario.name(),
                scenario.picture(),
                true
            );
            when(googleAuthService.validateIdToken(anyString())).thenReturn(googleInfo);
        } else {
            when(googleAuthService.validateIdToken(any())).thenThrow(new IllegalArgumentException("Invalid token"));
        }

        lenient().when(tokenProvider.generateToken(any())).thenReturn("google-jwt");

if (scenario.expectedException() != null) {
                assertThrows(scenario.expectedException(), () -> authService.googleLogin(scenario.email(), scenario.appId()));
        } else {
                if (scenario.appId().equals("dashboard") && scenario.existingUser() != null && scenario.existingUser().getRole() == Role.CUSTOMER) {
assertThrows(AccessDeniedException.class, () -> authService.googleLogin(scenario.email(), scenario.appId()));
return;
}
if (scenario.appId().equals("store") && scenario.existingUser() != null && scenario.existingUser().getRole() == Role.ADMIN) {
assertThrows(AccessDeniedException.class, () -> authService.googleLogin(scenario.email(), scenario.appId()));
                        return;
                }

                LoginResponse response = authService.googleLogin(scenario.email(), scenario.appId());
            assertNotNull(response);
            if (scenario.expectedName() != null) {
                assertEquals(scenario.expectedName(), response.getName());
            }
            
            if (scenario.expectSave()) {
                verify(userRepository, atLeastOnce()).save(any(User.class));
            }
        }
    }

    // --- REGISTRATION TESTS ---

    private record RegisterScenario(
            String description,
            UserPrincipal principal,
            String email,
            String name,
            String role,
            boolean userExists,
            boolean isVerified,
            Class<? extends Throwable> expectedException,
            Role expectedRoleSaved,
            String expectedEmailContextName
    ) {}

    private static Stream<Arguments> provideRegisterScenarios() {
        User adminUser = User.builder().id(UUID.randomUUID()).email("admin@test.com").role(Role.ADMIN).build();
        User customerUser = User.builder().id(UUID.randomUUID()).email("cust@test.com").role(Role.CUSTOMER).build();
        UserPrincipal adminPrincipal = UserPrincipal.create(adminUser);
        UserPrincipal customerPrincipal = UserPrincipal.create(customerUser);

        return Stream.of(
            // [CF] Caminhos Felizes
            Arguments.of(new RegisterScenario("Admin registra Employee", adminPrincipal, "new@t.com", "Name", "EMPLOYEE", false, false, null, Role.EMPLOYEE, "Name")),
            Arguments.of(new RegisterScenario("Cliente registra-se com nome", customerPrincipal, "new2@t.com", "Real Name", null, false, false, null, Role.CUSTOMER, "Real Name")),
            Arguments.of(new RegisterScenario("Cliente registra-se sem nome", customerPrincipal, "new3@t.com", null, null, false, false, null, Role.CUSTOMER, "Usuário")),
            
            // [FE] Falhas de Domínio / Conflitos
            Arguments.of(new RegisterScenario("Conflito: Email já verificado", null, "cust@test.com", "Name", null, true, true, ConflictException.class, null, null)),
            Arguments.of(new RegisterScenario("Reenvio: Email existente não verificado", null, "cust@test.com", "Name", null, true, false, null, Role.CUSTOMER, "Name"))
        );
    }

    @ParameterizedTest(name = "{index} - {0}")
    @MethodSource("provideRegisterScenarios")
    @DisplayName("DDT: Registro de usuários (Admin vs Cliente, Conflitos)")
    void register_Ddt(RegisterScenario scenario) {
        if (scenario.userExists()) {
            User existing = User.builder()
                .id(UUID.randomUUID())
                .email(scenario.email())
                .name(scenario.name())
                .role(Role.CUSTOMER)
                .emailVerified(scenario.isVerified())
                .verificationSentAt(LocalDateTime.now().minusMinutes(5))
                .build();
            when(userRepository.findByEmail(scenario.email())).thenReturn(Optional.of(existing));
            if (scenario.isVerified()) {
                // Para conflito de verificado
            } else {
                when(userRepository.existsByEmail(scenario.email())).thenReturn(true);
            }
        } else {
            when(userRepository.findByEmail(scenario.email())).thenReturn(Optional.empty());
            when(userRepository.existsByEmail(scenario.email())).thenReturn(false);
        }

if (scenario.expectedException() != null) {
                assertThrows(scenario.expectedException(), () -> authService.register(scenario.email(), "password", scenario.name(), scenario.role(), null, null, null, scenario.principal()));
        } else {
                authService.register(scenario.email(), "password", scenario.name(), scenario.role(), null, null, null, scenario.principal());
            
            if (scenario.expectedRoleSaved() != null) {
                verify(userRepository, atLeastOnce()).save(argThat(u -> u.getEmail().equals(scenario.email()) && u.getRole() == scenario.expectedRoleSaved()));
            }

            if (scenario.expectedEmailContextName() != null && !principalIsAdmin(scenario.principal())) {
                verify(communicationService, atLeastOnce()).sendAutomation(eq(AutomationType.USER_VERIFY), eq(scenario.email()), 
                    argThat((EmailContext ctx) -> scenario.expectedEmailContextName().equals(ctx.name())));
            }
        }
    }

    private boolean principalIsAdmin(UserPrincipal p) {
        return p != null && p.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }

    // --- VERIFICATION TESTS ---

    private record VerifyScenario(
            String description,
            String email,
            String code,
            User userOnRepo,
            Class<? extends Throwable> expectedException,
            String expectedResult
    ) {}

    private static Stream<Arguments> provideVerifyScenarios() {
        User unverified = User.builder().email("v@t.com").verificationCode("123456").emailVerified(false).build();
        
        return Stream.of(
            Arguments.of(new VerifyScenario("Sucesso", "v@t.com", "123456", unverified, null, "Conta verificada com sucesso.")),
            Arguments.of(new VerifyScenario("Usuário não encontrado", "none@t.com", "123", null, NotFoundException.class, null)),
            Arguments.of(new VerifyScenario("Código Inválido", "v@t.com", "000000", unverified, IllegalArgumentException.class, null))
        );
    }

@ParameterizedTest(name = "{index} - {0}")
    @MethodSource("provideVerifyScenarios")
    @DisplayName("DDT: Verificação de conta")
    void verifyCustomer_Ddt(VerifyScenario scenario) {
        if (scenario.userOnRepo() == null) {
                when(userRepository.findByEmail(scenario.email())).thenReturn(Optional.empty());
        } else {
                when(userRepository.findByEmail(scenario.email())).thenReturn(Optional.of(scenario.userOnRepo()));
        }

        if (scenario.expectedException() != null) {
                assertThrows(scenario.expectedException(), () -> authService.verifyCustomer(scenario.email(), scenario.code()));
        } else {
                String result = authService.verifyCustomer(scenario.email(), scenario.code());
                assertEquals(scenario.expectedResult(), result);
                assertTrue(scenario.userOnRepo().getEmailVerified());
        }
    }

    private record CreateEmployeeScenario(
        String description,
        UserPrincipal principal,
        String email,
        String roleStr,
        User existingUser,
        Class<? extends Throwable> expectedException,
        Role expectedRoleSaved
    ) {}

    private static Stream<Arguments> provideCreateEmployeeScenarios() {
        User adminUser = User.builder().id(UUID.randomUUID()).email("admin@test.com").role(Role.ADMIN).build();
        User customerUser = User.builder().id(UUID.randomUUID()).email("cust@test.com").role(Role.CUSTOMER).build();
        UserPrincipal adminPrincipal = UserPrincipal.create(adminUser);
        UserPrincipal customerPrincipal = UserPrincipal.create(customerUser);

        return Stream.of(
            Arguments.of(new CreateEmployeeScenario("Sucesso: Admin cria Employee", adminPrincipal, "e@t.com", "EMPLOYEE", null, null, Role.EMPLOYEE)),
            Arguments.of(new CreateEmployeeScenario("Sucesso: Admin cria Admin", adminPrincipal, "a2@t.com", "ADMIN", null, null, Role.ADMIN)),
            Arguments.of(new CreateEmployeeScenario("Sucesso: Role Null -> Employee", adminPrincipal, "e2@t.com", null, null, null, Role.EMPLOYEE)),
            Arguments.of(new CreateEmployeeScenario("Erro: Sem principal", null, "e@t.com", "EMPLOYEE", null, AccessDeniedException.class, null)),
            Arguments.of(new CreateEmployeeScenario("Erro: Cliente tenta criar", customerPrincipal, "e@t.com", "EMPLOYEE", null, AccessDeniedException.class, null)),
            Arguments.of(new CreateEmployeeScenario("Erro: Conflito de email", adminPrincipal, "admin@test.com", "EMPLOYEE", adminUser, ConflictException.class, null))
        );
    }

@ParameterizedTest(name = "{index} - {0}")
    @MethodSource("provideCreateEmployeeScenarios")
    @DisplayName("DDT: Criação de funcionários/admins")
    void createEmployee_Ddt(CreateEmployeeScenario scenario) {
        if (scenario.existingUser() == null) {
                when(userRepository.findByEmail(scenario.email())).thenReturn(Optional.empty());
        } else {
                when(userRepository.findByEmail(scenario.email())).thenReturn(Optional.of(scenario.existingUser()));
        }

        if (scenario.expectedException() != null) {
                assertThrows(scenario.expectedException(), () -> authService.createEmployee("Name", scenario.email(), "ps", scenario.roleStr(), null, null, null, scenario.principal()));
        } else {
                authService.createEmployee("Name", scenario.email(), "ps", scenario.roleStr(), null, null, null, scenario.principal());
                verify(userRepository).save(argThat(u -> u.getRole() == scenario.expectedRoleSaved()));
        }
    }

    private void setupSecurityContext(String role) {
        SecurityContextHolder.setContext(securityContext);
        Authentication auth = mock(Authentication.class);
        when(securityContext.getAuthentication()).thenReturn(auth);
        List<SimpleGrantedAuthority> authorities = Collections.singletonList(new SimpleGrantedAuthority(role));
        doReturn(authorities).when(auth).getAuthorities();
        User userForPrincipal = role.equals("ROLE_ADMIN") ? admin : customer;
        when(auth.getPrincipal()).thenReturn(UserPrincipal.create(userForPrincipal));
    }
}

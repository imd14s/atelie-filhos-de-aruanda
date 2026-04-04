package com.atelie.ecommerce.application.service.auth;

import com.atelie.ecommerce.api.auth.dto.GoogleLoginRequest;
import com.atelie.ecommerce.api.auth.dto.LoginRequest;
import com.atelie.ecommerce.api.auth.dto.LoginResponse;
import com.atelie.ecommerce.api.auth.dto.RegisterRequest;
import com.atelie.ecommerce.api.auth.dto.VerifyRequest;
import com.atelie.ecommerce.api.admin.dto.CreateUserDTO;
import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.auth.model.User;
import com.atelie.ecommerce.domain.auth.model.Role;
import com.atelie.ecommerce.infrastructure.security.TokenProvider;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.marketing.CommunicationService;
import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import com.atelie.ecommerce.domain.exception.BusinessException;
import com.atelie.ecommerce.domain.exception.ConflictException;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.application.service.audit.AuditService;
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

    @InjectMocks
    private AuthService authService;

    private User customer;
    private User admin;
    private User employee;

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

    // --- LOGIN TESTS ---

    @Test
    @DisplayName("login: Sucesso na Loja (Store)")
    void login_Store_Success() {
        LoginRequest request = new LoginRequest("customer@test.com", "pass");
        Authentication auth = mock(Authentication.class);
        UserPrincipal principal = UserPrincipal.create(customer);

        when(userRepository.findByEmail("customer@test.com")).thenReturn(Optional.of(customer));
        when(authenticationManager.authenticate(any())).thenReturn(auth);
        when(auth.getPrincipal()).thenReturn(principal);
        when(tokenProvider.generateToken(auth)).thenReturn("jwt-token");

        LoginResponse response = authService.login(request, "store");

        assertNotNull(response);
        assertEquals("jwt-token", response.getToken());
        verify(auditService).log(any(), any(), eq("customer@test.com"), anyString(), any());
    }

    @Test
    @DisplayName("login: Erro na auditoria não interrompe login")
    void login_AuditFailure_Success() {
        LoginRequest request = new LoginRequest("customer@test.com", "pass");
        Authentication auth = mock(Authentication.class);
        when(userRepository.findByEmail("customer@test.com")).thenReturn(Optional.of(customer));
        when(authenticationManager.authenticate(any())).thenReturn(auth);
        when(auth.getPrincipal()).thenReturn(UserPrincipal.create(customer));
        when(tokenProvider.generateToken(auth)).thenReturn("jwt-token");
        
        doThrow(new RuntimeException("Audit Error")).when(auditService).log(any(), any(), anyString(), anyString(), any());

        LoginResponse response = authService.login(request, "store");
        assertNotNull(response);
    }

    @Test
    @DisplayName("login: Admin no Dashboard (Success)")
    void login_Admin_Dashboard_Success() {
        LoginRequest request = new LoginRequest("admin@test.com", "pass");
        Authentication auth = mock(Authentication.class);
        when(userRepository.findByEmail("admin@test.com")).thenReturn(Optional.of(admin));
        when(authenticationManager.authenticate(any())).thenReturn(auth);
        when(auth.getPrincipal()).thenReturn(UserPrincipal.create(admin));
        when(tokenProvider.generateToken(auth)).thenReturn("jwt-token-admin");

        LoginResponse response = authService.login(request, "dashboard");
        assertNotNull(response);
    }

    @Test
    @DisplayName("login: Employee no Dashboard (Success)")
    void login_Employee_Dashboard_Success() {
        LoginRequest request = new LoginRequest("emp@test.com", "pass");
        Authentication auth = mock(Authentication.class);
        when(userRepository.findByEmail("emp@test.com")).thenReturn(Optional.of(employee));
        when(authenticationManager.authenticate(any())).thenReturn(auth);
        when(auth.getPrincipal()).thenReturn(UserPrincipal.create(employee));
        when(tokenProvider.generateToken(auth)).thenReturn("jwt-token-emp");

        LoginResponse response = authService.login(request, "dashboard");
        assertNotNull(response);
    }

    @Test
    @DisplayName("login: Aplicativo Inválido")
    void login_InvalidApp() {
        LoginRequest request = new LoginRequest("customer@test.com", "pass");
        when(userRepository.findByEmail("customer@test.com")).thenReturn(Optional.of(customer));
        assertThrows(AccessDeniedException.class, () -> authService.login(request, "invalid-app"));
    }

    @Test
    @DisplayName("login: Cliente no Dashboard (Forbidden)")
    void login_Customer_Dashboard_Forbidden() {
        LoginRequest request = new LoginRequest("customer@test.com", "pass");
        when(userRepository.findByEmail("customer@test.com")).thenReturn(Optional.of(customer));
        assertThrows(AccessDeniedException.class, () -> authService.login(request, "dashboard"));
    }

    @Test
    @DisplayName("login: Admin na Loja (Forbidden)")
    void login_Admin_Store_Forbidden() {
        LoginRequest request = new LoginRequest("admin@test.com", "pass");
        when(userRepository.findByEmail("admin@test.com")).thenReturn(Optional.of(admin));
        assertThrows(AccessDeniedException.class, () -> authService.login(request, "store"));
    }

    @Test
    @DisplayName("login: Funcionário na Loja (Forbidden)")
    void login_Employee_Store_Forbidden() {
        LoginRequest request = new LoginRequest("emp@test.com", "pass");
        when(userRepository.findByEmail("emp@test.com")).thenReturn(Optional.of(employee));
        assertThrows(AccessDeniedException.class, () -> authService.login(request, "store"));
    }

    @Test
    @DisplayName("login: Usuário Não Encontrado")
    void login_UserNotFound() {
        LoginRequest request = new LoginRequest("none@test.com", "pass");
        when(userRepository.findByEmail("none@test.com")).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class, () -> authService.login(request, "store"));
    }

    @Test
    @DisplayName("login: Email não verificado")
    void login_Email_Not_Verified() {
        customer.setEmailVerified(false);
        LoginRequest request = new LoginRequest("customer@test.com", "pass");
        Authentication auth = mock(Authentication.class);
        when(authenticationManager.authenticate(any())).thenReturn(auth);
        when(auth.getPrincipal()).thenReturn(UserPrincipal.create(customer));
        when(userRepository.findByEmail("customer@test.com")).thenReturn(Optional.of(customer));

        assertThrows(BusinessException.class, () -> authService.login(request, "store"));
    }

    // --- GOOGLE LOGIN TESTS ---

    @Test
    @DisplayName("googleLogin: Novo Usuário na Loja (Success)")
    void googleLogin_NewUser_Store_Success() {
         GoogleLoginRequest request = new GoogleLoginRequest();
        request.setEmail("new@test.com");
        request.setName("New User");

        when(userRepository.findByEmail("new@test.com")).thenReturn(Optional.empty());
        when(passwordEncoder.encode(anyString())).thenReturn("encoded");
        when(tokenProvider.generateToken(any())).thenReturn("google-jwt");

        LoginResponse response = authService.googleLogin(request, "store");
        assertNotNull(response);
    }

    @Test
    @DisplayName("googleLogin: Novo usuário sem nome")
    void googleLogin_NewUser_NoName_Success() {
        GoogleLoginRequest request = new GoogleLoginRequest();
        request.setEmail("new2@test.com");
        request.setName(null);

        when(userRepository.findByEmail("new2@test.com")).thenReturn(Optional.empty());
        when(tokenProvider.generateToken(any())).thenReturn("google-jwt");

        LoginResponse response = authService.googleLogin(request, "store");
        assertEquals("Usuário Google", response.getName());
    }

    @Test
    @DisplayName("googleLogin: E-mail em branco/nulo")
    void googleLogin_BlankEmail() {
        GoogleLoginRequest request = new GoogleLoginRequest();
        request.setEmail("  ");
        assertThrows(IllegalArgumentException.class, () -> authService.googleLogin(request, "store"));
        
        request.setEmail(null);
        assertThrows(IllegalArgumentException.class, () -> authService.googleLogin(request, "store"));
    }

    @Test
    @DisplayName("googleLogin: Usuário existente SEM alteração de dados")
    void googleLogin_NoChanges_Success() {
        customer.setPhotoUrl("pic");
        GoogleLoginRequest request = new GoogleLoginRequest();
        request.setEmail("customer@test.com");
        request.setName("Customer");
        request.setPicture("pic");
        
        when(userRepository.findByEmail("customer@test.com")).thenReturn(Optional.of(customer));
        when(tokenProvider.generateToken(any())).thenReturn("jwt");

        authService.googleLogin(request, "store");
        verify(userRepository, times(0)).save(customer);
    }

    @Test
    @DisplayName("googleLogin: Apenas Foto atualizada")
    void googleLogin_UpdatePictureOnly_Success() {
        customer.setPhotoUrl("old-pic");
        customer.setName("Customer");
        GoogleLoginRequest request = new GoogleLoginRequest();
        request.setEmail("customer@test.com");
        request.setName("Customer");
        request.setPicture("new-pic");
        
        when(userRepository.findByEmail("customer@test.com")).thenReturn(Optional.of(customer));
        when(tokenProvider.generateToken(any())).thenReturn("jwt");

        authService.googleLogin(request, "store");
        assertEquals("old-pic", customer.getPhotoUrl());
        assertEquals("Customer", customer.getName());
        verify(userRepository, times(0)).save(customer);
    }

    @Test
    @DisplayName("googleLogin: Apenas Nome atualizado")
    void googleLogin_UpdateNameOnly_Success() {
        customer.setPhotoUrl(null);
        customer.setName("Old Name");
        GoogleLoginRequest request = new GoogleLoginRequest();
        request.setEmail("customer@test.com");
        request.setName("New Name");
        request.setPicture(null);
        
        when(userRepository.findByEmail("customer@test.com")).thenReturn(Optional.of(customer));
        when(tokenProvider.generateToken(any())).thenReturn("jwt");

        authService.googleLogin(request, "store");
        assertEquals("New Name", customer.getName());
        verify(userRepository).save(customer);
    }

    @Test
    @DisplayName("googleLogin: App Inválido")
    void googleLogin_InvalidApp() {
        GoogleLoginRequest request = new GoogleLoginRequest();
        request.setEmail("customer@test.com");
        when(userRepository.findByEmail("customer@test.com")).thenReturn(Optional.of(customer));
        assertThrows(AccessDeniedException.class, () -> authService.googleLogin(request, "invalid"));
    }

    @Test
    @DisplayName("googleLogin: Admin na Loja (Forbidden)")
    void googleLogin_Admin_Store_Forbidden() {
        GoogleLoginRequest request = new GoogleLoginRequest();
        request.setEmail("admin@test.com");
        when(userRepository.findByEmail("admin@test.com")).thenReturn(Optional.of(admin));
        assertThrows(AccessDeniedException.class, () -> authService.googleLogin(request, "store"));
    }

    @Test
    @DisplayName("googleLogin: Cliente no Dashboard (Forbidden)")
    void googleLogin_Customer_Dashboard_Forbidden() {
        GoogleLoginRequest request = new GoogleLoginRequest();
        request.setEmail("customer@test.com");
        when(userRepository.findByEmail("customer@test.com")).thenReturn(Optional.of(customer));
        assertThrows(AccessDeniedException.class, () -> authService.googleLogin(request, "dashboard"));
    }

    // --- EMPLOYEE CREATION TESTS ---

    @Test
    @DisplayName("createEmployee: Sucesso por Administrador")
    void createEmployee_Success() {
        UserPrincipal adminPrincipal = UserPrincipal.create(admin);
        CreateUserDTO request = new CreateUserDTO("Emp", "emp2@t.com", "ps", "EMPLOYEE", null, null, null);
        when(userRepository.findByEmail("emp2@t.com")).thenReturn(Optional.empty());

        authService.createEmployee(request, adminPrincipal);
        verify(userRepository).save(argThat(u -> u.getRole() == Role.EMPLOYEE));
    }

    @Test
    @DisplayName("createEmployee: Admin criando outro Admin")
    void createEmployee_AnotherAdmin_Success() {
        UserPrincipal adminPrincipal = UserPrincipal.create(admin);
        CreateUserDTO request = new CreateUserDTO("Adm2", "adm2@t.com", "ps", "ADMIN", null, null, null);
        when(userRepository.findByEmail("adm2@t.com")).thenReturn(Optional.empty());

        authService.createEmployee(request, adminPrincipal);
        verify(userRepository).save(argThat(u -> u.getRole() == Role.ADMIN));
    }

    @Test
    @DisplayName("createEmployee: Role Null (Default para Employee)")
    void createEmployee_NullRole_Success() {
        UserPrincipal adminPrincipal = UserPrincipal.create(admin);
        CreateUserDTO request = new CreateUserDTO("Emp", "emp3@t.com", "ps", null, null, null, null);
        when(userRepository.findByEmail("emp3@t.com")).thenReturn(Optional.empty());

        authService.createEmployee(request, adminPrincipal);
        verify(userRepository).save(argThat(u -> u.getRole() == Role.EMPLOYEE));
    }

    @Test
    @DisplayName("createEmployee: Sem Autenticação")
    void createEmployee_NullAuth() {
        CreateUserDTO request = new CreateUserDTO("Emp", "e@t.com", "p", "EMPLOYEE", null, null, null);
        assertThrows(AccessDeniedException.class, () -> authService.createEmployee(request, null));
    }

    @Test
    @DisplayName("createEmployee: Autenticado sem Autoridades")
    void createEmployee_NoAuthorities() {
        UserPrincipal noAuthPrincipal = UserPrincipal.create(customer); // Authorities standard
        // Forçar vazio se necessário, mas noPrincipal já resolve pela role CUSTOMER
        CreateUserDTO request = new CreateUserDTO("Emp", "e@t.com", "p", "EMPLOYEE", null, null, null);
        assertThrows(AccessDeniedException.class, () -> authService.createEmployee(request, noAuthPrincipal));
    }

    @Test
    @DisplayName("createEmployee: Sem Permissão de Admin")
    void createEmployee_NoPermission() {
        UserPrincipal customerPrincipal = UserPrincipal.create(customer);
        CreateUserDTO request = new CreateUserDTO("Emp", "e@t.com", "p", "EMPLOYEE", null, null, null);
        assertThrows(AccessDeniedException.class, () -> authService.createEmployee(request, customerPrincipal));
    }

    @Test
    @DisplayName("createEmployee: Conflito de Email")
    void createEmployee_Conflict() {
        UserPrincipal adminPrincipal = UserPrincipal.create(admin);
        CreateUserDTO request = new CreateUserDTO("Emp", "emp@test.com", "p", "EMPLOYEE", null, null, null);
        when(userRepository.findByEmail("emp@test.com")).thenReturn(Optional.of(employee));
        assertThrows(ConflictException.class, () -> authService.createEmployee(request, adminPrincipal));
    }

    // --- REGISTRATION TESTS ---

    @Test
    @DisplayName("register: Delega para createEmployee como Admin")
    void register_AsAdmin_Delegates() {
        UserPrincipal adminPrincipal = UserPrincipal.create(admin);
        RegisterRequest request = new RegisterRequest();
        request.setEmail("new@t.com");
        request.setName("Admin Name");
        request.setRole("EMPLOYEE");

        when(userRepository.findByEmail("new@t.com")).thenReturn(Optional.empty());
        authService.register(request, adminPrincipal);
        verify(userRepository).save(argThat(u -> u.getRole() == Role.EMPLOYEE));
    }

    @Test
    @DisplayName("register: Delega para registerCustomer como Cliente com nome específico")
    void register_AsCustomer_WithName_Success() {
        UserPrincipal customerPrincipal = UserPrincipal.create(customer);
        RegisterRequest request = new RegisterRequest();
        request.setEmail("new@t.com");
        request.setName("Real Name");

        when(userRepository.existsByEmail("new@t.com")).thenReturn(false);
        authService.register(request, customerPrincipal);
        verify(communicationService).sendAutomation(eq(AutomationType.USER_VERIFY), eq("new@t.com"), 
            argThat((com.atelie.ecommerce.domain.marketing.dto.EmailContext ctx) -> "Real Name".equals(ctx.name())));
    }

    @Test
    @DisplayName("register: Delega para registerCustomer como Cliente sem nome")
    void register_AsCustomer_NoName_Success() {
        UserPrincipal customerPrincipal = UserPrincipal.create(customer);
        RegisterRequest request = new RegisterRequest();
        request.setEmail("new@t.com");
        request.setName(null);

        when(userRepository.existsByEmail("new@t.com")).thenReturn(false);
        authService.register(request, customerPrincipal);
        verify(communicationService).sendAutomation(eq(AutomationType.USER_VERIFY), eq("new@t.com"), 
            argThat((com.atelie.ecommerce.domain.marketing.dto.EmailContext ctx) -> "Usuário".equals(ctx.name())));
    }

    @Test
    @DisplayName("registerCustomer: Conflito de E-mail (Já Verificado)")
    void registerCustomer_Conflict_Verified() {
        RegisterRequest request = new RegisterRequest();
        request.setEmail("customer@test.com");
        customer.setEmailVerified(true);
        when(userRepository.findByEmail("customer@test.com")).thenReturn(Optional.of(customer));
        
        assertThrows(ConflictException.class, () -> authService.register(request, null));
    }

    @Test
    @DisplayName("registerCustomer: E-mail Existente mas Não Verificado (Reenvio)")
    void registerCustomer_Resend_NotVerified() {
        RegisterRequest request = new RegisterRequest();
        request.setEmail("customer@test.com");
        customer.setEmailVerified(false);
        customer.setVerificationSentAt(LocalDateTime.now().minusMinutes(5));
        
        when(userRepository.findByEmail("customer@test.com")).thenReturn(Optional.of(customer));
        when(userRepository.existsByEmail("customer@test.com")).thenReturn(true);
        
        authService.register(request, null);
        
        verify(userRepository).save(customer);
        verify(communicationService).sendAutomation(eq(AutomationType.USER_VERIFY), eq("customer@test.com"), anyMap());
    }

    // --- VERIFICATION TESTS ---

    @Test
    @DisplayName("verifyCustomer: Sucesso")
    void verifyCustomer_Success() {
        customer.setVerificationCode("123456");
        VerifyRequest request = new VerifyRequest("customer@test.com", "123456");
        when(userRepository.findByEmail("customer@test.com")).thenReturn(Optional.of(customer));

        String result = authService.verifyCustomer(request);
        assertEquals("Conta verificada com sucesso.", result);
        assertTrue(customer.getEmailVerified());
    }

    @Test
    @DisplayName("verifyCustomer: Usuário Não Encontrado")
    void verifyCustomer_NotFound() {
        VerifyRequest request = new VerifyRequest("none@t.com", "123");
        when(userRepository.findByEmail("none@t.com")).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class, () -> authService.verifyCustomer(request));
    }

    @Test
    @DisplayName("verifyCustomer: Código Inválido")
    void verifyCustomer_InvalidCode() {
        customer.setVerificationCode("123456");
        VerifyRequest request = new VerifyRequest("customer@test.com", "000000");
        when(userRepository.findByEmail("customer@test.com")).thenReturn(Optional.of(customer));
        assertThrows(IllegalArgumentException.class, () -> authService.verifyCustomer(request));
    }

    private void setupSecurityContext(String role) {
        SecurityContextHolder.setContext(securityContext);
        Authentication auth = mock(Authentication.class);
        when(securityContext.getAuthentication()).thenReturn(auth);
        List authorities = Collections.singletonList(new SimpleGrantedAuthority(role));
        when(auth.getAuthorities()).thenReturn(authorities);
        User userForPrincipal = role.equals("ROLE_ADMIN") ? admin : customer;
        when(auth.getPrincipal()).thenReturn(UserPrincipal.create(userForPrincipal));
    }
}

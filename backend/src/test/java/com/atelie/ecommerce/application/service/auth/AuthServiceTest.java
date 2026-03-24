package com.atelie.ecommerce.application.service.auth;

import com.atelie.ecommerce.api.auth.dto.LoginRequest;
import com.atelie.ecommerce.api.auth.dto.LoginResponse;
import com.atelie.ecommerce.api.auth.dto.RegisterRequest;
import com.atelie.ecommerce.api.auth.dto.VerifyRequest;
import com.atelie.ecommerce.api.common.exception.ConflictException;
import com.atelie.ecommerce.api.common.exception.NotFoundException;
import com.atelie.ecommerce.application.service.audit.AuditService;
import com.atelie.ecommerce.application.service.marketing.CommunicationService;
import com.atelie.ecommerce.domain.auth.model.Role;
import com.atelie.ecommerce.domain.auth.model.User;
import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.infrastructure.persistence.marketing.JpaEmailQueueRepository;
import com.atelie.ecommerce.infrastructure.security.TokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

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

    @InjectMocks
    private AuthService authService;

    private RegisterRequest registerRequest;

    @org.junit.jupiter.api.BeforeEach
    void setUp() {
        registerRequest = new RegisterRequest();
        registerRequest.setName("João Silva");
        registerRequest.setEmail("joao@example.com");
        registerRequest.setPassword("password123");
        registerRequest.setCellphone("123456789");
    }

    @org.junit.jupiter.api.AfterEach
    void tearDown() {
        org.springframework.security.core.context.SecurityContextHolder.clearContext();
    }

    @Test
    void registerCustomer_Success() {
        // Arrange
        when(userRepository.existsByEmail(anyString())).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("encodedPassword");

        // Act
        authService.registerCustomer(registerRequest);

        // Assert
        verify(userRepository, times(1)).save(argThat(user -> 
            user.getName().equals(registerRequest.getName()) &&
            user.getEmail().equals(registerRequest.getEmail()) &&
            user.getRole() == Role.CUSTOMER &&
            user.getCellphone().equals("123456789")
        ));
        verify(communicationService, times(1)).sendAutomation(
            eq(AutomationType.USER_VERIFY),
            eq(registerRequest.getEmail()),
            anyMap()
        );
    }

    @Test
    void registerCustomer_EmailAlreadyVerified_ThrowsConflictException() {
        // Arrange
        User user = User.builder()
            .email(registerRequest.getEmail())
            .emailVerified(true)
            .build();
        when(userRepository.findByEmail(registerRequest.getEmail())).thenReturn(Optional.of(user));

        // Act & Assert
        assertThrows(ConflictException.class, () -> authService.registerCustomer(registerRequest));
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void registerCustomer_EmailNotVerified_UpdatesCodeAndReturns() {
        // Arrange
        User user = spy(User.builder()
            .name("João Silva")
            .email(registerRequest.getEmail())
            .emailVerified(false)
            .build());
        when(userRepository.findByEmail(registerRequest.getEmail())).thenReturn(Optional.of(user));
        when(userRepository.existsByEmail(registerRequest.getEmail())).thenReturn(true);

        // Act
        authService.registerCustomer(registerRequest);

        // Assert
        verify(user).setVerificationCode(anyString());
        verify(userRepository).save(user);
        verify(communicationService).sendAutomation(eq(AutomationType.USER_VERIFY), eq(registerRequest.getEmail()), anyMap());
    }

    @Test
    void verifyCustomer_Success() {
        // Arrange
        VerifyRequest verifyRequest = new VerifyRequest("joao@example.com", "123456");
        User user = User.builder()
            .name("João")
            .email("joao@example.com")
            .password("pass")
            .role(Role.CUSTOMER)
            .verificationCode("123456")
            .build();

        when(userRepository.findByEmail(verifyRequest.getEmail())).thenReturn(Optional.of(user));

        // Act
        String result = authService.verifyCustomer(verifyRequest);

        // Assert
        assertEquals("Conta verificada com sucesso.", result);
        assertTrue(user.getEmailVerified());
        assertTrue(user.getActive());
        assertNull(user.getVerificationCode());
        verify(userRepository, times(1)).save(user);
    }

    @Test
    void verifyCustomer_InvalidCode_ThrowsIllegalArgumentException() {
        // Arrange
        VerifyRequest verifyRequest = new VerifyRequest("joao@example.com", "wrong_code");
        User user = User.builder()
            .name("João")
            .email("joao@example.com")
            .password("pass")
            .role(Role.CUSTOMER)
            .verificationCode("123456")
            .build();

        when(userRepository.findByEmail(verifyRequest.getEmail())).thenReturn(Optional.of(user));

        // Act & Assert
        assertThrows(IllegalArgumentException.class, () -> authService.verifyCustomer(verifyRequest));
        verify(userRepository, never()).save(user);
    }

    @Test
    void verifyCustomer_UserNotFound_ThrowsNotFoundException() {
        // Arrange
        VerifyRequest verifyRequest = new VerifyRequest("nonexistent@example.com", "123456");
        when(userRepository.findByEmail(verifyRequest.getEmail())).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(NotFoundException.class, () -> authService.verifyCustomer(verifyRequest));
    }

    @Test
    void createEmployee_Success() {
        // Arrange
        com.atelie.ecommerce.api.admin.dto.CreateUserDTO employeeRequest = new com.atelie.ecommerce.api.admin.dto.CreateUserDTO();
        employeeRequest.setName("Funcionario");
        employeeRequest.setEmail("emp@example.com");
        employeeRequest.setPassword("pass");
        employeeRequest.setRole("EMPLOYEE");
        employeeRequest.setCellphone("11888888888");

        org.springframework.security.core.Authentication adminAuth = mock(org.springframework.security.core.Authentication.class);
        org.springframework.security.core.GrantedAuthority adminAuthority = () -> "ROLE_ADMIN";
        lenient().doReturn(java.util.Collections.singletonList(adminAuthority)).when(adminAuth).getAuthorities();
        
        org.springframework.security.core.context.SecurityContextHolder.getContext().setAuthentication(adminAuth);
        
        when(userRepository.findByEmail(anyString())).thenReturn(java.util.Optional.empty());
        when(passwordEncoder.encode(anyString())).thenReturn("encoded");

        // Act
        authService.createEmployee(employeeRequest);

        // Assert
        verify(userRepository, times(1)).save(argThat(user -> 
            user.getCellphone().equals("11888888888")
        ));
        
        org.springframework.security.core.context.SecurityContextHolder.clearContext();
    }

    @Test
    void createEmployee_NotAdmin_ThrowsAccessDeniedException() {
        // Arrange
        com.atelie.ecommerce.api.admin.dto.CreateUserDTO employeeRequest = new com.atelie.ecommerce.api.admin.dto.CreateUserDTO();
        org.springframework.security.core.Authentication userAuth = mock(org.springframework.security.core.Authentication.class);
        lenient().doReturn(java.util.Collections.emptyList()).when(userAuth).getAuthorities();
        org.springframework.security.core.context.SecurityContextHolder.getContext().setAuthentication(userAuth);

        // Act & Assert
        assertThrows(org.springframework.security.access.AccessDeniedException.class, () -> authService.createEmployee(employeeRequest));
        
        org.springframework.security.core.context.SecurityContextHolder.clearContext();
    }

    @Test
    void googleLogin_NewUser_Success() {
        // Arrange
        com.atelie.ecommerce.api.auth.dto.GoogleLoginRequest request = new com.atelie.ecommerce.api.auth.dto.GoogleLoginRequest();
        request.setEmail("google@example.com");
        request.setName("Google User");
        request.setAccessToken("token");

        when(userRepository.findByEmail(request.getEmail())).thenReturn(Optional.empty());
        when(passwordEncoder.encode(anyString())).thenReturn("encoded");
        
        User savedUser = User.builder()
            .name("Google User")
            .email("google@example.com")
            .password("encoded")
            .role(Role.CUSTOMER)
            .id(UUID.randomUUID())
            .emailVerified(true)
            .build();
        when(userRepository.save(any(User.class))).thenReturn(savedUser);
        
        when(tokenProvider.generateToken(any())).thenReturn("mock-jwt");

        // Act
        LoginResponse response = authService.googleLogin(request, "store");

        // Assert
        assertNotNull(response);
        assertEquals("mock-jwt", response.getToken());
        assertEquals("google@example.com", response.getEmail());
        verify(userRepository, times(1)).save(any(User.class));
    }

    @Test
    void googleLogin_ExistingUser_Success() {
        // Arrange
        com.atelie.ecommerce.api.auth.dto.GoogleLoginRequest request = new com.atelie.ecommerce.api.auth.dto.GoogleLoginRequest();
        request.setEmail("existing@example.com");
        request.setName("Existing User");

        User existingUser = User.builder()
            .name("Old Name")
            .email("existing@example.com")
            .password("pass")
            .role(Role.CUSTOMER)
            .id(UUID.randomUUID())
            .emailVerified(true)
            .build();
        
        when(userRepository.findByEmail(request.getEmail())).thenReturn(Optional.of(existingUser));
        when(userRepository.save(any(User.class))).thenReturn(existingUser);
        when(tokenProvider.generateToken(any())).thenReturn("mock-jwt");

        // Act
        LoginResponse response = authService.googleLogin(request, "store");

        // Assert
        assertNotNull(response);
        assertEquals("Existing User", existingUser.getName()); // Should have updated
        verify(userRepository, times(1)).save(existingUser);
    }
}

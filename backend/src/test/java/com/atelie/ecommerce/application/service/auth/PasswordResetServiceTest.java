package com.atelie.ecommerce.application.service.auth;

import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.application.service.config.DynamicConfigService;
import com.atelie.ecommerce.application.service.marketing.CommunicationService;
import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import com.atelie.ecommerce.domain.marketing.dto.EmailContext;
import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.auth.model.User;
import com.atelie.ecommerce.domain.auth.model.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PasswordResetServiceTest {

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

    private User user;

    @BeforeEach
    void setUp() {
        user = User.builder()
            .name("Test User")
            .email("test@example.com")
            .password("old-password")
            .role(Role.CUSTOMER)
            .build();
    }

    @Test
    void requestReset_Success() {
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(user));
        when(configService.requireString("app.frontend-url")).thenReturn("http://localhost:5173");

        passwordResetService.requestReset("test@example.com");

        assertNotNull(user.getResetPasswordToken());
        assertNotNull(user.getResetPasswordExpiresAt());
        verify(userRepository).save(user);
        verify(communicationService).sendAutomation(eq(AutomationType.PASSWORD_RESET), eq("test@example.com"), any(EmailContext.class));
    }

    @Test
    void requestReset_UserNotFound() {
        when(userRepository.findByEmail("notfound@example.com")).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> passwordResetService.requestReset("notfound@example.com"));
    }

    @Test
    void resetPassword_Success() {
        user.setResetPasswordToken("valid-token");
        user.setResetPasswordExpiresAt(LocalDateTime.now().plusHours(1));
        when(userRepository.findByResetPasswordToken("valid-token")).thenReturn(Optional.of(user));
        when(passwordEncoder.encode("new-password")).thenReturn("encoded-new-password");

        passwordResetService.resetPassword("valid-token", "new-password");

        assertEquals("encoded-new-password", user.getPassword());
        assertNull(user.getResetPasswordToken());
        assertNull(user.getResetPasswordExpiresAt());
        verify(userRepository).save(user);
    }

    @Test
    void resetPassword_InvalidToken() {
        when(userRepository.findByResetPasswordToken("invalid-token")).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> passwordResetService.resetPassword("invalid-token", "new-password"));
    }

    @Test
    void resetPassword_ExpiredToken() {
        user.setResetPasswordToken("expired-token");
        user.setResetPasswordExpiresAt(LocalDateTime.now().minusMinutes(1));
        when(userRepository.findByResetPasswordToken("expired-token")).thenReturn(Optional.of(user));

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, 
            () -> passwordResetService.resetPassword("expired-token", "new-password"));
        
        assertEquals("Token expirado.", exception.getMessage());
    }
}

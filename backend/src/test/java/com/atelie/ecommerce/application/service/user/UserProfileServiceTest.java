package com.atelie.ecommerce.application.service.user;

import com.atelie.ecommerce.api.common.exception.BusinessException;
import com.atelie.ecommerce.api.common.exception.NotFoundException;
import com.atelie.ecommerce.api.user.dto.ChangePasswordRequest;
import com.atelie.ecommerce.application.service.marketing.CommunicationService;
import com.atelie.ecommerce.domain.marketing.model.AutomationType;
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

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserProfileServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private CommunicationService communicationService;

    @InjectMocks
    private UserProfileService userProfileService;

    private User user;
    private UUID userId;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        user = User.builder()
            .name("Test User")
            .email("test@example.com")
            .password("encoded-old-password")
            .role(Role.CUSTOMER)
            .id(userId)
            .build();
    }

    @Test
    void changePassword_Success() {
        ChangePasswordRequest request = new ChangePasswordRequest("old-password", "new-password", "new-password");
        
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("old-password", "encoded-old-password")).thenReturn(true);
        when(passwordEncoder.encode("new-password")).thenReturn("encoded-new-password");

        userProfileService.changePassword(userId, request);

        assertEquals("encoded-new-password", user.getPassword());
        verify(userRepository).save(user);
        verify(communicationService).sendAutomation(eq(AutomationType.PASSWORD_CHANGE), eq("test@example.com"), anyMap());
    }

    @Test
    void changePassword_PasswordsDoNotMatch() {
        ChangePasswordRequest request = new ChangePasswordRequest("old-password", "new-password", "wrong-confirm");

        BusinessException exception = assertThrows(BusinessException.class, 
            () -> userProfileService.changePassword(userId, request));
        
        assertEquals("A nova senha e a confirmação não coincidem.", exception.getMessage());
    }

    @Test
    void changePassword_UserNotFound() {
        ChangePasswordRequest request = new ChangePasswordRequest("old-password", "new-password", "new-password");
        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> userProfileService.changePassword(userId, request));
    }

    @Test
    void changePassword_CurrentPasswordIncorrect() {
        ChangePasswordRequest request = new ChangePasswordRequest("wrong-old-password", "new-password", "new-password");
        
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong-old-password", "encoded-old-password")).thenReturn(false);

        BusinessException exception = assertThrows(BusinessException.class, 
            () -> userProfileService.changePassword(userId, request));
        
        assertEquals("A senha atual está incorreta.", exception.getMessage());
    }
}

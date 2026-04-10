package com.atelie.ecommerce.application.service.auth;

import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.auth.model.Role;
import com.atelie.ecommerce.domain.auth.model.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserApplicationServiceDDTTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserApplicationService service;

    @Test
    void syncAdminUser_ExistingUser_PasswordIsUpdated() {
        String email = "admin@example.com";
        String password = "newPassword123";

        User existingUser = User.builder()
                .id(java.util.UUID.randomUUID())
                .name("Admin")
                .email(email)
                .password("oldEncodedPassword")
                .role(Role.EMPLOYEE)
                .build();

        when(userRepository.findByEmail(email)).thenReturn(Optional.of(existingUser));
        when(passwordEncoder.encode(any())).thenReturn("encodedNewPassword");

        service.syncAdminUser(email, password);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());

        User savedUser = userCaptor.getValue();
        assertEquals(Role.ADMIN, savedUser.getRole());
        assertEquals("encodedNewPassword", savedUser.getPassword());
    }

    @Test
    void syncAdminUser_NewUser_CreatesAdminUser() {
        String email = "newadmin@example.com";
        String password = "securePassword123";

        when(userRepository.findByEmail(email)).thenReturn(Optional.empty());
        when(passwordEncoder.encode(any())).thenReturn("encodedPassword");

        service.syncAdminUser(email, password);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());

        User savedUser = userCaptor.getValue();
        assertEquals(email, savedUser.getEmail());
        assertEquals("Administrator", savedUser.getName());
        assertEquals(Role.ADMIN, savedUser.getRole());
        assertTrue(savedUser.getEmailVerified());
        assertTrue(savedUser.getActive());
    }

    @Test
    void syncAdminUser_ExistingAdmin_RoleIsPreserved() {
        String email = "admin@example.com";
        String password = "password";

        User existingUser = User.builder()
                .id(java.util.UUID.randomUUID())
                .name("Admin")
                .email(email)
                .password("encoded")
                .role(Role.ADMIN)
                .build();

        when(userRepository.findByEmail(email)).thenReturn(Optional.of(existingUser));
        when(passwordEncoder.encode(any())).thenReturn("encodedNew");

        service.syncAdminUser(email, password);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());

        assertEquals(Role.ADMIN, userCaptor.getValue().getRole());
    }
}
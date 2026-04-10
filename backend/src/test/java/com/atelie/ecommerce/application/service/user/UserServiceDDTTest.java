package com.atelie.ecommerce.application.service.user;

import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.auth.model.Role;
import com.atelie.ecommerce.domain.auth.model.User;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceDDTTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UserService service;

    @Test
    void findByEmail_ExistingUser_ReturnsUser() {
        String email = "test@example.com";
        User expectedUser = User.builder()
                .id(UUID.randomUUID())
                .name("Test User")
                .email(email)
                .role(Role.CUSTOMER)
                .build();

        when(userRepository.findByEmail(email)).thenReturn(Optional.of(expectedUser));

        User result = service.findByEmail(email);

        assertNotNull(result);
        assertEquals(email, result.getEmail());
    }

    @Test
    void findByEmail_NonExistingUser_ThrowsNotFoundException() {
        String email = "nonexistent@example.com";

        when(userRepository.findByEmail(email)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.findByEmail(email));
    }

    @Test
    void countByRole_AdminRole_ReturnsCorrectCount() {
        String roleName = "ADMIN";
        when(userRepository.countByRole(roleName)).thenReturn(5L);

        long count = service.countByRole(roleName);

        assertEquals(5L, count);
    }

    @Test
    void countByRole_EmptyRole_ReturnsZero() {
        String roleName = "UNKNOWN";
        when(userRepository.countByRole(roleName)).thenReturn(0L);

        long count = service.countByRole(roleName);

        assertEquals(0L, count);
    }

    @Test
    void findStaffUsers_ContainsAdminAndEmployee_ReturnsStaffList() {
        User admin = User.builder()
                .id(UUID.randomUUID())
                .name("Admin User")
                .email("admin@test.com")
                .role(Role.ADMIN)
                .build();

        User employee = User.builder()
                .id(UUID.randomUUID())
                .name("Employee User")
                .email("employee@test.com")
                .role(Role.EMPLOYEE)
                .build();

        User customer = User.builder()
                .id(UUID.randomUUID())
                .name("Customer User")
                .email("customer@test.com")
                .role(Role.CUSTOMER)
                .build();

        when(userRepository.findAll()).thenReturn(List.of(admin, employee, customer));

        List<User> result = service.findStaffUsers();

        assertEquals(2, result.size());
        assertTrue(result.stream().allMatch(u -> u.getRole() == Role.ADMIN || u.getRole() == Role.EMPLOYEE));
    }

    @Test
    void findStaffUsers_NoStaffUsers_ReturnsEmptyList() {
        User customer = User.builder()
                .id(UUID.randomUUID())
                .name("Customer")
                .email("customer@test.com")
                .role(Role.CUSTOMER)
                .build();

        when(userRepository.findAll()).thenReturn(List.of(customer));

        List<User> result = service.findStaffUsers();

        assertTrue(result.isEmpty());
    }
}
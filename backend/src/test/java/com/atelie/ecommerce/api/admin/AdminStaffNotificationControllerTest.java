package com.atelie.ecommerce.api.admin;

import com.atelie.ecommerce.api.admin.mapper.StaffNotificationMapper;
import com.atelie.ecommerce.application.dto.admin.StaffNotificationConfigRequest;
import com.atelie.ecommerce.application.dto.admin.StaffNotificationResponseDTO;
import com.atelie.ecommerce.application.dto.admin.StaffUserResponse;
import com.atelie.ecommerce.application.service.notification.StaffNotificationService;
import com.atelie.ecommerce.application.service.user.UserService;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.domain.notification.model.StaffNotificationConfig;
import com.atelie.ecommerce.domain.notification.model.StaffNotificationType;
import com.atelie.ecommerce.domain.auth.model.User;
import com.atelie.ecommerce.domain.auth.model.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * DDT Tests for AdminStaffNotificationController - Staff Notification Management
 * 
 * Coverage:
 * - [Happy Path] List staff users
 * - [Happy Path] Get user notification configs
 * - [Happy Path] Update notification configs
 * - [Security] Unauthorized access blocked
 * - [Edge Case] Empty staff user list
 * - [Edge Case] User with no notification configs
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdminStaffNotificationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private StaffNotificationService staffNotificationService;

    @MockBean
    private UserService userService;

    @MockBean
    private StaffNotificationMapper notificationMapper;

    private UserPrincipal adminPrincipal;
    private UserPrincipal customerPrincipal;

    @BeforeEach
    void setUp() {
        adminPrincipal = UserPrincipal.create(
            "admin-id",
            "Admin User",
            "admin@test.com",
            "img.png",
            List.of(new SimpleGrantedAuthority("ROLE_ADMIN")),
            false
        );

        customerPrincipal = UserPrincipal.create(
            "customer-id",
            "Customer User",
            "customer@test.com",
            "img.png",
            List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")),
            false
        );
    }

    private void mockAuthentication(UserPrincipal principal) {
        Authentication auth = new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    private User createMockUser(UUID id, String name, String email, String role) {
        User user = mock(User.class);
        when(user.getId()).thenReturn(id);
        when(user.getName()).thenReturn(name);
        when(user.getEmail()).thenReturn(email);
        when(user.getRole()).thenReturn(Role.valueOf(role));
        return user;
    }

    /**
     * DDT Test Data: Staff User List Scenarios
     */
    static Stream<Arguments> staffUserListScenarios() {
        UUID userId1 = UUID.randomUUID();
        UUID userId2 = UUID.randomUUID();
        
        return Stream.of(
            Arguments.of(
                "Happy Path - List with multiple staff users",
                List.of(
                    createMockUserForStaff(userId1, "Admin User", "admin@test.com", "ADMIN"),
                    createMockUserForStaff(userId2, "Employee User", "emp@test.com", "EMPLOYEE")
                ),
                2
            ),
            Arguments.of(
                "Edge Case - Empty staff user list",
                List.of(),
                0
            ),
            Arguments.of(
                "Happy Path - Single admin user",
                List.of(
                    createMockUserForStaff(userId1, "Solo Admin", "solo@test.com", "ADMIN")
                ),
                1
            )
        );
    }

    private static User createMockUserForStaff(UUID id, String name, String email, String role) {
        User user = mock(User.class);
        when(user.getId()).thenReturn(id);
        when(user.getName()).thenReturn(name);
        when(user.getEmail()).thenReturn(email);
        when(user.getRole()).thenReturn(Role.valueOf(role));
        return user;
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("staffUserListScenarios")
    @DisplayName("GET /api/admin/staff-notifications/users - DDT scenarios")
    void listStaffUsers_ShouldReturnCorrectData(
            String description,
            List<User> mockUsers,
            int expectedSize
    ) throws Exception {
        mockAuthentication(adminPrincipal);
        
        when(userService.findStaffUsers()).thenReturn(mockUsers);

        mockMvc.perform(get("/api/admin/staff-notifications/users"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$").isArray())
            .andExpect(jsonPath("$.length()").value(expectedSize));

        verify(userService, times(1)).findStaffUsers();
    }

    /**
     * DDT Test Data: User Config Scenarios
     */
    static Stream<Arguments> userConfigScenarios() {
        UUID userId = UUID.randomUUID();
        
        return Stream.of(
            Arguments.of(
                "Happy Path - User with multiple configs",
                userId,
                List.of(
                    createMockNotificationConfig(userId, StaffNotificationType.ORDER_PLACED, true),
                    createMockNotificationConfig(userId, StaffNotificationType.ORDER_CANCELLED, false)
                ),
                2
            ),
            Arguments.of(
                "Edge Case - User with no configs",
                userId,
                List.of(),
                0
            ),
            Arguments.of(
                "Happy Path - User with single config",
                userId,
                List.of(
                    createMockNotificationConfig(userId, StaffNotificationType.NEW_BLOG_COMMENT, true)
                ),
                1
            )
        );
    }

    private static StaffNotificationConfig createMockNotificationConfig(UUID userId, StaffNotificationType type, boolean enabled) {
        return StaffNotificationConfig.builder()
            .userId(userId)
            .eventType(type)
            .enabled(enabled)
            .build();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("userConfigScenarios")
    @DisplayName("GET /api/admin/staff-notifications/{userId} - DDT scenarios")
    void getUserConfigs_ShouldReturnCorrectData(
            String description,
            UUID userId,
            List<StaffNotificationConfig> mockConfigs,
            int expectedSize
    ) throws Exception {
        mockAuthentication(adminPrincipal);
        
        when(staffNotificationService.getConfigsByUserId(userId)).thenReturn(mockConfigs);
        when(notificationMapper.toResponse(mockConfigs)).thenReturn(List.of());

        mockMvc.perform(get("/api/admin/staff-notifications/{userId}", userId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$").isArray());

        verify(staffNotificationService, times(1)).getConfigsByUserId(userId);
    }

    @Test
    @DisplayName("PUT /api/admin/staff-notifications/{userId} - Should update configs")
    void updateConfigs_ShouldSucceed() throws Exception {
        mockAuthentication(adminPrincipal);
        UUID userId = UUID.randomUUID();
        
        doNothing().when(staffNotificationService).updateConfigs(eq(userId), any());

        String requestBody = "[{\"eventType\":\"ORDER_CREATED\",\"enabled\":true}]";

        mockMvc.perform(put("/api/admin/staff-notifications/{userId}", userId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
            .andExpect(status().isNoContent());

        verify(staffNotificationService, times(1)).updateConfigs(eq(userId), any());
    }

    @Test
    @DisplayName("Security - GET /api/admin/staff-notifications/users - Should deny access for customer")
    void listStaffUsers_ShouldDenyAccessForCustomer() throws Exception {
        mockAuthentication(customerPrincipal);

        mockMvc.perform(get("/api/admin/staff-notifications/users"))
            .andExpect(status().isForbidden());

        verify(userService, never()).findStaffUsers();
    }

    @Test
    @DisplayName("Security - PUT /api/admin/staff-notifications/{userId} - Should deny access for customer")
    void updateConfigs_ShouldDenyAccessForCustomer() throws Exception {
        mockAuthentication(customerPrincipal);
        UUID userId = UUID.randomUUID();

        mockMvc.perform(put("/api/admin/staff-notifications/{userId}", userId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("[]"))
            .andExpect(status().isForbidden());

        verify(staffNotificationService, never()).updateConfigs(any(), any());
    }

    @Test
    @DisplayName("Integration - Staff users are mapped correctly")
    void listStaffUsers_ShouldMapFieldsCorrectly() throws Exception {
        mockAuthentication(adminPrincipal);
        UUID userId = UUID.randomUUID();
        User mockUser = createMockUserForStaff(userId, "Test User", "test@test.com", "ADMIN");
        
        when(userService.findStaffUsers()).thenReturn(List.of(mockUser));

        mockMvc.perform(get("/api/admin/staff-notifications/users"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].id").value(userId.toString()))
            .andExpect(jsonPath("$[0].name").value("Test User"))
            .andExpect(jsonPath("$[0].email").value("test@test.com"))
            .andExpect(jsonPath("$[0].role").value("ADMIN"));
    }
}

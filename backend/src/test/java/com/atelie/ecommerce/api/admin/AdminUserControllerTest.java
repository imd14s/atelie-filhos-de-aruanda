package com.atelie.ecommerce.api.admin;

import com.atelie.ecommerce.api.admin.mapper.AdminUserResponseMapper;
import com.atelie.ecommerce.application.dto.admin.AdminUserResponse;
import com.atelie.ecommerce.application.service.admin.AdminUserService;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.domain.auth.model.User;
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
import org.springframework.data.domain.*;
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
 * DDT Tests for AdminUserController - User Management
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdminUserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AdminUserService adminUserService;

    @MockBean
    private AdminUserResponseMapper userMapper;

    private UserPrincipal adminPrincipal;
    private UserPrincipal customerPrincipal;

    @BeforeEach
    void setUp() {
        adminPrincipal = UserPrincipal.create(
            "admin-id", "Admin User", "admin@test.com", "img.png",
            List.of(new SimpleGrantedAuthority("ROLE_ADMIN")), false
        );

        customerPrincipal = UserPrincipal.create(
            "customer-id", "Customer User", "customer@test.com", "img.png",
            List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")), false
        );
    }

    private void mockAuthentication(UserPrincipal principal) {
        Authentication auth = new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    private User createMockUser(UUID id, String name, String email) {
        User user = mock(User.class);
        when(user.getId()).thenReturn(id);
        when(user.getName()).thenReturn(name);
        when(user.getEmail()).thenReturn(email);
        return user;
    }

    private AdminUserResponse createMockResponse(UUID id, String name, String email) {
        return new AdminUserResponse(id, name, email, "EMPLOYEE", true, null, null, null, null, null, false);
    }

    static Stream<Arguments> createEmployeeScenarios() {
        return Stream.of(
            Arguments.of("Happy Path - Create employee", "John Doe", "john@example.com", "password123", "EMPLOYEE"),
            Arguments.of("Happy Path - Create admin", "Admin User", "admin@example.com", "securePass", "ADMIN"),
            Arguments.of("Edge Case - Minimal data", "Min", "min@example.com", "pass", "EMPLOYEE")
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("createEmployeeScenarios")
    @DisplayName("POST /api/admin/users - DDT scenarios")
    void createEmployee_ShouldSucceed(String description, String name, String email, String password, String role) throws Exception {
        mockAuthentication(adminPrincipal);
        
        UUID newUserId = UUID.randomUUID();
        User mockUser = createMockUser(newUserId, name, email);
        AdminUserResponse mockResponse = createMockResponse(newUserId, name, email);
        
        when(adminUserService.createEmployee(any(), any(UserPrincipal.class))).thenReturn(mockUser);
        when(userMapper.toResponse(mockUser)).thenReturn(mockResponse);

        String requestBody = String.format("{\"name\":\"%s\",\"email\":\"%s\",\"password\":\"%s\",\"role\":\"%s\"}", name, email, password, role);

        mockMvc.perform(post("/api/admin/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value(newUserId.toString()));

        verify(adminUserService, times(1)).createEmployee(any(), any(UserPrincipal.class));
    }

    static Stream<Arguments> listEmployeesScenarios() {
        UUID userId1 = UUID.randomUUID();
        UUID userId2 = UUID.randomUUID();
        
        return Stream.of(
            Arguments.of("Happy Path - Multiple employees", 
                new PageImpl<>(List.of(
                    createMockUserForList(userId1, "User 1", "user1@test.com"),
                    createMockUserForList(userId2, "User 2", "user2@test.com")
                ), PageRequest.of(0, 10), 2), 2),
            Arguments.of("Edge Case - Empty list", new PageImpl<>(List.of(), PageRequest.of(0, 10), 0), 0),
            Arguments.of("Happy Path - Single employee",
                new PageImpl<>(List.of(createMockUserForList(userId1, "Single User", "single@test.com")), PageRequest.of(0, 10), 1), 1)
        );
    }

    private static User createMockUserForList(UUID id, String name, String email) {
        User user = mock(User.class);
        when(user.getId()).thenReturn(id);
        when(user.getName()).thenReturn(name);
        when(user.getEmail()).thenReturn(email);
        return user;
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("listEmployeesScenarios")
    @DisplayName("GET /api/admin/users - DDT scenarios")
    void listEmployees_ShouldReturnCorrectData(String description, Page<User> mockUsers, int expectedSize) throws Exception {
        mockAuthentication(adminPrincipal);
        
        when(adminUserService.listByRole(nullable(String.class), nullable(String.class), any(Pageable.class))).thenReturn(mockUsers);
        
        for (User user : mockUsers) {
            UUID uId = user.getId();
            String uName = user.getName();
            String uEmail = user.getEmail();
            when(userMapper.toResponse(user)).thenReturn(createMockResponse(uId, uName, uEmail));
        }

        mockMvc.perform(get("/api/admin/users"))
            .andDo(org.springframework.test.web.servlet.result.MockMvcResultHandlers.print())
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content.length()").value(expectedSize));

        verify(adminUserService, times(1)).listByRole(any(), any(), any(Pageable.class));
    }

    @Test
    @DisplayName("PUT /api/admin/users/{id} - Should update employee")
    void updateEmployee_ShouldSucceed() throws Exception {
        mockAuthentication(adminPrincipal);
        UUID userId = UUID.randomUUID();
        
        User mockUser = createMockUser(userId, "Updated Name", "updated@example.com");
        AdminUserResponse mockResponse = createMockResponse(userId, "Updated Name", "updated@example.com");
        
        when(adminUserService.update(eq(userId), any(), any(UserPrincipal.class))).thenReturn(mockUser);
        when(userMapper.toResponse(mockUser)).thenReturn(mockResponse);

        mockMvc.perform(put("/api/admin/users/{id}", userId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Updated Name\",\"email\":\"updated@example.com\",\"role\":\"EMPLOYEE\",\"active\":true}"))
            .andExpect(status().isOk());

        verify(adminUserService, times(1)).update(eq(userId), any(), any(UserPrincipal.class));
    }

    @Test
    @DisplayName("DELETE /api/admin/users/{id} - Should delete user")
    void deleteUser_ShouldSucceed() throws Exception {
        mockAuthentication(adminPrincipal);
        UUID userId = UUID.randomUUID();
        
        doNothing().when(adminUserService).delete(eq(userId), any(UserPrincipal.class));

        mockMvc.perform(delete("/api/admin/users/{id}", userId))
            .andExpect(status().isNoContent());

        verify(adminUserService, times(1)).delete(eq(userId), any(UserPrincipal.class));
    }

    @Test
    @DisplayName("Security - POST /api/admin/users - Should deny access for customer")
    void createEmployee_ShouldDenyAccessForCustomer() throws Exception {
        mockAuthentication(customerPrincipal);

        mockMvc.perform(post("/api/admin/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Test\",\"email\":\"test@test.com\",\"password\":\"pass\",\"role\":\"EMPLOYEE\"}"))
            .andExpect(status().isForbidden());

        verify(adminUserService, never()).createEmployee(any(), any());
    }

    @Test
    @DisplayName("Security - GET /api/admin/users - Should deny access for customer")
    void listEmployees_ShouldDenyAccessForCustomer() throws Exception {
        mockAuthentication(customerPrincipal);

        mockMvc.perform(get("/api/admin/users"))
            .andExpect(status().isForbidden());

        verify(adminUserService, never()).listByRole(any(), any(), any());
    }

    @Test
    @DisplayName("Integration - List with role filter")
    void listEmployees_ShouldFilterByRole() throws Exception {
        mockAuthentication(adminPrincipal);
        when(adminUserService.listByRole(eq("ADMIN"), nullable(String.class), any(Pageable.class)))
            .thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 10), 0));

        mockMvc.perform(get("/api/admin/users").param("role", "ADMIN"))
            .andExpect(status().isOk());

        verify(adminUserService, times(1)).listByRole(eq("ADMIN"), nullable(String.class), any(Pageable.class));
    }
}

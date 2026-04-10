package com.atelie.ecommerce.api.admin;

import com.atelie.ecommerce.application.dto.admin.TenantSetupRequestDTO;
import com.atelie.ecommerce.application.dto.admin.TenantSetupResponseDTO;
import com.atelie.ecommerce.application.security.UserPrincipal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * DDT Tests for TenantSetupController - Tenant Setup Wizard
 * 
 * Coverage:
 * - [Happy Path] Get setup status
 * - [Happy Path] Save setup configuration
 * - [Happy Path] Update setup configuration
 * - [Happy Path] Validate setup
 * - [Security] Unauthorized access blocked
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class TenantSetupControllerTest {

    @Autowired
    private MockMvc mockMvc;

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

    @Test
    @DisplayName("GET /api/admin/tenant-setup - Should return setup status")
    void getSetupStatus_ShouldSucceed() throws Exception {
        mockAuthentication(adminPrincipal);

        mockMvc.perform(get("/api/admin/tenant-setup"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").exists())
            .andExpect(jsonPath("$.name").exists())
            .andExpect(jsonPath("$.setupComplete").exists());
    }

    @Test
    @DisplayName("POST /api/admin/tenant-setup - Should save setup")
    void saveSetup_ShouldSucceed() throws Exception {
        mockAuthentication(adminPrincipal);

        String requestBody = "{\"name\":\"My Store\",\"description\":\"Store description\",\"address\":\"Rua Teste, 100\",\"city\":\"São Paulo\",\"phone\":\"(11) 99999-9999\"}";

        mockMvc.perform(post("/api/admin/tenant-setup")
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.name").value("My Store"))
            .andExpect(jsonPath("$.setupComplete").value(true));
    }

    @Test
    @DisplayName("PUT /api/admin/tenant-setup - Should update setup")
    void updateSetup_ShouldSucceed() throws Exception {
        mockAuthentication(adminPrincipal);

        String requestBody = "{\"name\":\"Updated Store\",\"description\":\"Updated description\",\"address\":\"Nova Rua, 200\",\"city\":\"Rio de Janeiro\",\"phone\":\"(21) 88888-8888\"}";

        mockMvc.perform(put("/api/admin/tenant-setup")
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.name").value("Updated Store"));
    }

    @Test
    @DisplayName("GET /api/admin/tenant-setup/validate - Should return validation status")
    void validateSetup_ShouldSucceed() throws Exception {
        mockAuthentication(adminPrincipal);

        mockMvc.perform(get("/api/admin/tenant-setup/validate"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.complete").exists());
    }

    @Test
    @DisplayName("Security - GET /api/admin/tenant-setup - Should deny access for customer")
    void getSetupStatus_ShouldDenyAccessForCustomer() throws Exception {
        mockAuthentication(customerPrincipal);

        mockMvc.perform(get("/api/admin/tenant-setup"))
            .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Security - POST /api/admin/tenant-setup - Should deny access for customer")
    void saveSetup_ShouldDenyAccessForCustomer() throws Exception {
        mockAuthentication(customerPrincipal);

        mockMvc.perform(post("/api/admin/tenant-setup")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Test\"}"))
            .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Security - PUT /api/admin/tenant-setup - Should deny access for customer")
    void updateSetup_ShouldDenyAccessForCustomer() throws Exception {
        mockAuthentication(customerPrincipal);

        mockMvc.perform(put("/api/admin/tenant-setup")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Test\"}"))
            .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Integration - Setup returns all required fields")
    void getSetupStatus_ShouldReturnAllFields() throws Exception {
        mockAuthentication(adminPrincipal);

        mockMvc.perform(get("/api/admin/tenant-setup"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").exists())
            .andExpect(jsonPath("$.name").exists())
            .andExpect(jsonPath("$.description").exists())
            .andExpect(jsonPath("$.address").exists())
            .andExpect(jsonPath("$.city").exists())
            .andExpect(jsonPath("$.phone").exists())
            .andExpect(jsonPath("$.setupComplete").exists())
            .andExpect(jsonPath("$.createdAt").exists())
            .andExpect(jsonPath("$.updatedAt").exists());
    }
}

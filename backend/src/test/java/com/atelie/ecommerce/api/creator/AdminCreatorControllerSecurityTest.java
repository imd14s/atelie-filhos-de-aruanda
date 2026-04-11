package com.atelie.ecommerce.api.creator;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Testes de segurança DDT para AdminCreatorController.
 * Focados em validação de RBAC, injeção e ataques de segurança.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("AdminCreatorController Security Tests")
public class AdminCreatorControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @DisplayName("GET /api/admin/creators - Should return 401 when user is anonymous")
    void getAll_ShouldReturn401_WhenAnonymous() throws Exception {
        mockMvc.perform(get("/api/admin/creators"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("GET /api/admin/creators/{id} - Should return 403 when user has no ADMIN role")
    @WithMockUser(username = "user", roles = { "USER" })
    void getById_ShouldReturn403_WhenNotAdmin() throws Exception {
        mockMvc.perform(get("/api/admin/creators/{id}", UUID.randomUUID()))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("POST /api/admin/creators - Should prevent SQL injection in request")
    @WithMockUser(username = "admin", roles = { "ADMIN" })
    void create_ShouldPreventSqlInjection() throws Exception {
        String maliciousInput = "'; DROP TABLE creators; --";
        String body = String.format("{\"userId\":\"%s\",\"name\":\"%s\",\"email\":\"test@example.com\"}", 
            UUID.randomUUID(), maliciousInput);
        
        mockMvc.perform(post("/api/admin/creators")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
                .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("GET /api/admin/creators/{id} - Should prevent ID enumeration")
    @WithMockUser(username = "admin", roles = { "ADMIN" })
    void getById_ShouldPreventEnumeration() throws Exception {
        // Testa com UUID inválido
        String invalidId = "invalid-uuid";
        
        mockMvc.perform(get("/api/admin/creators/{id}", invalidId))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("PUT /api/admin/creators/{id}/commission - Should validate commission rate bounds")
    @WithMockUser(username = "admin", roles = { "ADMIN" })
    void updateCommission_ShouldValidateBounds() throws Exception {
        UUID creatorId = UUID.randomUUID();
        
        // Testa comissão negativa
        String negativeBody = "{\"commissionRate\": -5.0}";
        mockMvc.perform(put("/api/admin/creators/{id}/commission", creatorId)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(negativeBody))
                .andExpect(status().isBadRequest());
        
        // Testa comissão acima do máximo (50%)
        String excessiveBody = "{\"commissionRate\": 75.0}";
        mockMvc.perform(put("/api/admin/creators/{id}/commission", creatorId)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(excessiveBody))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("PUT /api/admin/creators/{id}/coupon - Should validate discount percentage")
    @WithMockUser(username = "admin", roles = { "ADMIN" })
    void updateCoupon_ShouldValidateDiscount() throws Exception {
        UUID creatorId = UUID.randomUUID();
        
        // Testa desconto acima do máximo permitido (5%)
        String excessiveDiscount = "{\"discountPercentage\": 10.0, \"couponCode\": \"TEST\", \"usageLimit\": 100}";
        mockMvc.perform(put("/api/admin/creators/{id}/coupon", creatorId)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(excessiveDiscount))
                .andExpect(status().isBadRequest());
    }
}

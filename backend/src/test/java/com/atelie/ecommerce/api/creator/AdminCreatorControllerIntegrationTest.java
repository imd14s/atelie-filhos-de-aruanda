package com.atelie.ecommerce.api.creator;

import com.atelie.ecommerce.api.creator.mapper.CreatorMapper;
import com.atelie.ecommerce.application.dto.creator.CreatorDTO;
import com.atelie.ecommerce.application.dto.creator.CreatorRequest;
import com.atelie.ecommerce.domain.creator.model.Creator;
import com.atelie.ecommerce.domain.creator.model.CreatorStatus;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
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
import java.time.LocalDateTime;
import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

/**
 * Teste de integração DDT para AdminCreatorController.
 * Segue metodologia Data-Driven Testing com cobertura completa.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("AdminCreatorController Integration Tests")
public class AdminCreatorControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CreatorMapper creatorMapper;

    @BeforeEach
    void setup() {
        // Setup para cada teste
    }

    @Test
    @WithMockUser(username = "admin", roles = { "ADMIN" })
    @DisplayName("GET /api/admin/creators - Should return empty list when no creators exist")
    void getAll_ShouldReturnEmptyList_WhenNoCreators() throws Exception {
        mockMvc.perform(get("/api/admin/creators"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.creators").isArray())
                .andExpect(jsonPath("$.creators").isEmpty());
    }

    @Test
    @WithMockUser(username = "admin", roles = { "ADMIN" })
    @DisplayName("GET /api/admin/creators/{id} - Should return 404 when creator not found")
    void getById_ShouldReturn404_WhenNotFound() throws Exception {
        UUID nonExistentId = UUID.randomUUID();
        
        mockMvc.perform(get("/api/admin/creators/{id}", nonExistentId))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = "admin", roles = { "ADMIN" })
    @DisplayName("POST /api/admin/creators - Should create creator when request is valid")
    void create_ShouldCreateCreator_WhenValidRequest() throws Exception {
        CreatorRequest request = new CreatorRequest(
            UUID.randomUUID(),
            "Test Creator",
            "test@example.com"
        );

        mockMvc.perform(post("/api/admin/creators")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());
    }

    @Test
    @WithMockUser(username = "admin", roles = { "ADMIN" })
    @DisplayName("POST /api/admin/creators - Should return 400 when request is invalid")
    void create_ShouldReturn400_WhenInvalidRequest() throws Exception {
        CreatorRequest request = new CreatorRequest(
            null,
            null,
            null
        );

        mockMvc.perform(post("/api/admin/creators")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(username = "admin", roles = { "ADMIN" })
    @DisplayName("PATCH /api/admin/creators/{id}/approve - Should approve creator")
    void approveCreator_ShouldApprove_WhenValid() throws Exception {
        UUID creatorId = UUID.randomUUID();
        
        // TODO: Criar creator antes de aprovar
        
        mockMvc.perform(patch("/api/admin/creators/{id}/approve", creatorId)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "admin", roles = { "ADMIN" })
    @DisplayName("PATCH /api/admin/creators/{id}/reject - Should reject creator")
    void rejectCreator_ShouldReject_WhenValid() throws Exception {
        UUID creatorId = UUID.randomUUID();
        
        mockMvc.perform(patch("/api/admin/creators/{id}/reject", creatorId)
                .with(csrf()))
                .andExpect(status().isNoContent());
    }

    @Test
    @WithMockUser(username = "admin", roles = { "ADMIN" })
    @DisplayName("PATCH /api/admin/creators/{id}/suspend - Should suspend creator")
    void suspendCreator_ShouldSuspend_WhenValid() throws Exception {
        UUID creatorId = UUID.randomUUID();
        
        mockMvc.perform(patch("/api/admin/creators/{id}/suspend", creatorId)
                .with(csrf()))
                .andExpect(status().isNoContent());
    }

    @Test
    @WithMockUser(username = "admin", roles = { "ADMIN" })
    @DisplayName("PATCH /api/admin/creators/{id}/reinstate - Should reinstate creator")
    void reinstateCreator_ShouldReinstate_WhenValid() throws Exception {
        UUID creatorId = UUID.randomUUID();
        
        mockMvc.perform(patch("/api/admin/creators/{id}/reinstate", creatorId)
                .with(csrf()))
                .andExpect(status().isNoContent());
    }

    @Test
    @WithMockUser(username = "admin", roles = { "ADMIN" })
    @DisplayName("PUT /api/admin/creators/{id}/commission - Should update commission")
    void updateCommission_ShouldUpdate_WhenValid() throws Exception {
        UUID creatorId = UUID.randomUUID();
        String body = "{\"commissionRate\": 15.0}";
        
        mockMvc.perform(put("/api/admin/creators/{id}/commission", creatorId)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
                .andExpect(status().isNoContent());
    }

    @Test
    @WithMockUser(username = "admin", roles = { "ADMIN" })
    @DisplayName("PUT /api/admin/creators/{id}/coupon - Should update coupon config")
    void updateCoupon_ShouldUpdate_WhenValid() throws Exception {
        UUID creatorId = UUID.randomUUID();
        String body = "{\"discountPercentage\": 5.0, \"couponCode\": \"TEST10\", \"usageLimit\": 100}";
        
        mockMvc.perform(put("/api/admin/creators/{id}/coupon", creatorId)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
                .andExpect(status().isNoContent());
    }

    @Test
    @WithMockUser(username = "admin", roles = { "ADMIN" })
    @DisplayName("GET /api/admin/creators/{id}/commissions - Should return commissions")
    void getCommissions_ShouldReturnList() throws Exception {
        UUID creatorId = UUID.randomUUID();
        
        mockMvc.perform(get("/api/admin/creators/{id}/commissions", creatorId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    @WithMockUser(username = "admin", roles = { "ADMIN" })
    @DisplayName("GET /api/admin/creators/{id}/metrics - Should return metrics")
    void getMetrics_ShouldReturnMetrics() throws Exception {
        UUID creatorId = UUID.randomUUID();
        
        mockMvc.perform(get("/api/admin/creators/{id}/metrics", creatorId))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("GET /api/admin/creators - Should return 403 when user is not ADMIN")
    @WithMockUser(username = "user", roles = { "USER" })
    void getAll_ShouldReturn403_WhenNotAdmin() throws Exception {
        mockMvc.perform(get("/api/admin/creators"))
                .andExpect(status().isForbidden());
    }
}

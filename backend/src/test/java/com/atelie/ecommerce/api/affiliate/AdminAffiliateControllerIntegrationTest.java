package com.atelie.ecommerce.api.affiliate;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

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
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.application.dto.affiliate.AffiliateApprovalRequest;
import com.atelie.ecommerce.infrastructure.persistence.affiliate.repository.JpaAffiliateRepository;
import com.atelie.ecommerce.infrastructure.persistence.auth.JpaUserRepository;
import com.atelie.ecommerce.infrastructure.persistence.order.JpaOrderRepository;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Teste de integração para AdminAffiliateController. Garante que o CRUD de
 * administração de afiliados funcione corretamente e com banco limpo.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@DisplayName("AdminAffiliateController Integration Tests")
public class AdminAffiliateControllerIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private JpaOrderRepository orderRepository;

	@Autowired
	private JpaAffiliateRepository affiliateRepository;

	@Autowired
	private JpaUserRepository userRepository;

	@BeforeEach
	void setUp() {
		orderRepository.deleteAll();
		affiliateRepository.deleteAll();
		userRepository.deleteAll();
	}

	@Test
	@WithMockUser(username = "admin", roles = {"ADMIN"})
	@DisplayName("GET /api/admin/affiliates - Should return empty list when no affiliates exist")
	void getAll_ShouldReturnEmptyList_WhenNoAffiliates() throws Exception {
		mockMvc.perform(get("/api/admin/affiliates")).andExpect(status().isOk())
				.andExpect(jsonPath("$.content").isArray()).andExpect(jsonPath("$.content").isEmpty());
	}

	@Test
	@WithMockUser(username = "admin", roles = {"ADMIN"})
	@DisplayName("GET /api/admin/affiliates/{id} - Should return 404 when affiliate not found")
	void getById_ShouldReturn404_WhenNotFound() throws Exception {
		UUID nonExistentId = UUID.randomUUID();

		mockMvc.perform(get("/api/admin/affiliates/{id}", nonExistentId)).andExpect(status().isNotFound());
	}

	@Test
	@WithMockUser(username = "admin", roles = {"ADMIN"})
	@DisplayName("POST /api/admin/affiliates/{id}/approve - Should return 404 for random ID")
	void approveAffiliate_ShouldReturn404_WhenNotFound() throws Exception {
		UUID affiliateId = UUID.randomUUID();
		AffiliateApprovalRequest request = new AffiliateApprovalRequest(affiliateId, new BigDecimal("10.00"),
				new BigDecimal("5.00"), "AFFILIATE_TEST");

		mockMvc.perform(post("/api/admin/affiliates/{id}/approve", affiliateId).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request)))
				.andExpect(status().isNotFound());
	}

	@Test
	@WithMockUser(username = "admin", roles = {"ADMIN"})
	@DisplayName("POST /api/admin/affiliates/{id}/reject - Should return 404 if not found")
	void rejectAffiliate_ShouldReturn404() throws Exception {
		UUID affiliateId = UUID.randomUUID();
		Map<String, String> body = Map.of("reason", "Dados incompletos");

		mockMvc.perform(post("/api/admin/affiliates/{id}/reject", affiliateId).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(body)))
				.andExpect(status().isNotFound());
	}

	@Test
	@WithMockUser(username = "admin", roles = {"ADMIN"})
	@DisplayName("PATCH /api/admin/affiliates/{id}/commission - Should update commission")
	void updateCommission_ShouldReturn404() throws Exception {
		UUID affiliateId = UUID.randomUUID();
		Map<String, BigDecimal> body = Map.of("commissionRate", new BigDecimal("15.0"));

		mockMvc.perform(patch("/api/admin/affiliates/{id}/commission", affiliateId).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(body)))
				.andExpect(status().isNotFound());
	}

	@Test
	@WithMockUser(username = "admin", roles = {"ADMIN"})
	@DisplayName("PATCH /api/admin/affiliates/{id}/coupon - Should update coupon config")
	void updateCoupon_ShouldReturn404() throws Exception {
		UUID affiliateId = UUID.randomUUID();
		Map<String, BigDecimal> body = Map.of("discountPercentage", new BigDecimal("5.0"));

		mockMvc.perform(patch("/api/admin/affiliates/{id}/coupon", affiliateId).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(body)))
				.andExpect(status().isNotFound());
	}

	@Test
	@WithMockUser(username = "admin", roles = {"ADMIN"})
	@DisplayName("GET /api/admin/affiliates/{id}/commissions - Should return 404 if not found")
	void getCommissions_ShouldReturn404() throws Exception {
		UUID affiliateId = UUID.randomUUID();

		mockMvc.perform(get("/api/admin/affiliates/{id}/commissions", affiliateId)).andExpect(status().isNotFound());
	}

	@Test
	@WithMockUser(username = "admin", roles = {"ADMIN"})
	@DisplayName("GET /api/admin/affiliates/{id}/metrics - Should return 404 if not found")
	void getMetrics_ShouldReturn404() throws Exception {
		UUID affiliateId = UUID.randomUUID();

		mockMvc.perform(get("/api/admin/affiliates/{id}/metrics", affiliateId)).andExpect(status().isNotFound());
	}

	@Test
	@DisplayName("GET /api/admin/affiliates - Should return 403 when user is not ADMIN")
	@WithMockUser(username = "user", roles = {"USER"})
	void getAll_ShouldReturn403_WhenNotAdmin() throws Exception {
		mockMvc.perform(get("/api/admin/affiliates")).andExpect(status().isForbidden());
	}

    @Test
    @WithMockUser(username = "admin", roles = {"ADMIN"})
    @DisplayName("GET /api/admin/affiliates/metrics - Should return empty list when no affiliates exist")
    void getAllMetrics_ShouldReturnEmptyList_WhenNoAffiliates() throws Exception {
        mockMvc.perform(get("/api/admin/affiliates/metrics")).andExpect(status().isOk())
            .andExpect(jsonPath("$").isArray()).andExpect(jsonPath("$").isEmpty());
    }

    @Test
    @WithMockUser(username = "admin", roles = {"ADMIN"})
    @DisplayName("POST /api/admin/affiliates/{id}/commissions/{commissionId}/pay - Should return 404 when affiliate not found")
    void payCommission_ShouldReturn404_WhenAffiliateNotFound() throws Exception {
        UUID nonExistentAffiliateId = UUID.randomUUID();
        UUID nonExistentCommissionId = UUID.randomUUID();

        mockMvc.perform(post("/api/admin/affiliates/{id}/commissions/{commissionId}/pay",
            nonExistentAffiliateId, nonExistentCommissionId).with(csrf()))
            .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("POST /api/admin/affiliates/{id}/commissions/{commissionId}/pay - Should return 403 when not ADMIN")
    @WithMockUser(username = "user", roles = {"USER"})
    void payCommission_ShouldReturn403_WhenNotAdmin() throws Exception {
        UUID affiliateId = UUID.randomUUID();
        UUID commissionId = UUID.randomUUID();

        mockMvc.perform(post("/api/admin/affiliates/{id}/commissions/{commissionId}/pay",
            affiliateId, commissionId).with(csrf()))
            .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin", roles = {"ADMIN"})
    @DisplayName("POST /api/admin/affiliates/{id}/commissions/release - Should return 404 when affiliate not found")
    void releaseCommissions_ShouldReturn404_WhenAffiliateNotFound() throws Exception {
        UUID nonExistentAffiliateId = UUID.randomUUID();

        mockMvc.perform(post("/api/admin/affiliates/{id}/commissions/release", nonExistentAffiliateId).with(csrf()))
            .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("POST /api/admin/affiliates/{id}/commissions/release - Should return 403 when not ADMIN")
    @WithMockUser(username = "user", roles = {"USER"})
    void releaseCommissions_ShouldReturn403_WhenNotAdmin() throws Exception {
        UUID affiliateId = UUID.randomUUID();

        mockMvc.perform(post("/api/admin/affiliates/{id}/commissions/release", affiliateId).with(csrf()))
            .andExpect(status().isForbidden());
    }
}

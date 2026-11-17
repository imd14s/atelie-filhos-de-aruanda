package com.atelie.ecommerce.api.admin;

import static org.hamcrest.Matchers.is;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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

import com.atelie.ecommerce.domain.marketing.gateway.CouponGateway;

/**
 * Integracao do limite total "ilimitado" de cupons: {@code maxUsage} nulo cria
 * um cupom sem limite global de usos e {@code maxUsage} zero e rejeitado.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdminCouponUnlimitedIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private CouponGateway couponGateway;

	@BeforeEach
	void setup() {
		couponGateway.deleteAll();
	}

	@Test
	@WithMockUser(username = "admin", roles = { "ADMIN" })
	@DisplayName("POST /api/admin/marketing/coupons - maxUsage nulo cria cupom sem limite total")
	void createWithNullMaxUsageCreatesUnlimitedCoupon() throws Exception {
		mockMvc.perform(post("/api/admin/marketing/coupons").with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"code\":\"ILIMITADO10\",\"type\":\"PERCENTAGE\",\"value\":10,\"maxUsage\":null}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.code", is("ILIMITADO10")))
				.andExpect(jsonPath("$.usageLimit").doesNotExist());
	}

	@Test
	@WithMockUser(username = "admin", roles = { "ADMIN" })
	@DisplayName("POST /api/admin/marketing/coupons - maxUsage zero e rejeitado")
	void createWithZeroMaxUsageIsRejected() throws Exception {
		mockMvc.perform(post("/api/admin/marketing/coupons").with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"code\":\"ZERO10\",\"type\":\"PERCENTAGE\",\"value\":10,\"maxUsage\":0}"))
				.andExpect(status().isUnprocessableEntity());
	}

	@Test
	@WithMockUser(username = "admin", roles = { "ADMIN" })
	@DisplayName("POST /api/admin/marketing/coupons - maxUsage negativo e rejeitado")
	void createWithNegativeMaxUsageIsRejected() throws Exception {
		mockMvc.perform(post("/api/admin/marketing/coupons").with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"code\":\"NEG10\",\"type\":\"PERCENTAGE\",\"value\":10,\"maxUsage\":-5}"))
				.andExpect(status().isUnprocessableEntity());
	}

	@Test
	@WithMockUser(username = "admin", roles = { "ADMIN" })
	@DisplayName("GET /api/admin/marketing/coupons - cupom ilimitado devolve limite vazio")
	void listUnlimitedCouponReturnsNullUsageLimit() throws Exception {
		mockMvc.perform(post("/api/admin/marketing/coupons").with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"code\":\"LISTAILIM\",\"type\":\"PERCENTAGE\",\"value\":10,\"maxUsage\":null}"))
				.andExpect(status().isCreated());

		mockMvc.perform(get("/api/admin/marketing/coupons")).andExpect(status().isOk())
				.andExpect(jsonPath("$.content[0].code", is("LISTAILIM")))
				.andExpect(jsonPath("$.content[0].usageLimit").doesNotExist());
	}
}

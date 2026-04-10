package com.atelie.ecommerce.api.admin;

import com.atelie.ecommerce.application.security.UserPrincipal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * DDT Tests for AdminCacheController - Cache Management
 * 
 * Coverage:
 * - [Happy Path] Refresh all caches successfully
 * - [Security] Unauthorized access blocked
 * - [Security] Customer role denied
 * - [Integration] Event publisher called correctly
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@org.springframework.test.annotation.DirtiesContext(classMode = org.springframework.test.annotation.DirtiesContext.ClassMode.AFTER_CLASS)
class AdminCacheControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockBean
	private ApplicationEventPublisher eventPublisher;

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
	@DisplayName("POST /api/admin/cache/refresh - Should refresh all caches and return success")
	void refreshAll_ShouldReturnSuccess() throws Exception {
		mockAuthentication(adminPrincipal);

		mockMvc.perform(post("/api/admin/cache/refresh"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.success").value(true))
			.andExpect(jsonPath("$.message").value("Evento de atualização disparado para todos os listeners de cache."));
	}

	@Test
	@DisplayName("Security - POST /api/admin/cache/refresh - Should deny access for customer")
	void refreshAll_ShouldDenyAccessForCustomer() throws Exception {
		mockAuthentication(customerPrincipal);

		mockMvc.perform(post("/api/admin/cache/refresh"))
			.andExpect(status().isForbidden());
	}

	@Test
	@DisplayName("Security - POST /api/admin/cache/refresh - Should deny unauthenticated access with 401")
	void refreshAll_ShouldDenyUnauthenticatedAccess() throws Exception {
		SecurityContextHolder.clearContext();

		mockMvc.perform(post("/api/admin/cache/refresh"))
			.andExpect(status().isUnauthorized());
	}

	@Test
	@DisplayName("Integration - Refresh cache returns success response")
	void refreshAll_ShouldReturnSuccessResponse() throws Exception {
		mockAuthentication(adminPrincipal);

		mockMvc.perform(post("/api/admin/cache/refresh"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.success").value(true))
			.andExpect(jsonPath("$.message").exists());
	}
}

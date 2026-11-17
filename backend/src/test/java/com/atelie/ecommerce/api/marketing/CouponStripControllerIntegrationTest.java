package com.atelie.ecommerce.api.marketing;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import com.atelie.ecommerce.TestConstants;
import com.atelie.ecommerce.api.marketing.mapper.CouponStripMapper;
import com.atelie.ecommerce.application.dto.marketing.CouponStripCouponResponse;
import com.atelie.ecommerce.application.dto.marketing.CouponStripResponse;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.marketing.CouponService;
import com.atelie.ecommerce.application.service.marketing.CouponStripService;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.marketing.model.Coupon;
import com.atelie.ecommerce.domain.marketing.model.CouponStrip;

/**
 * DDT Tests for the coupon strip endpoints - faixa de cupom da loja.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CouponStripControllerIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@MockBean
	private CouponStripService couponStripService;

	@MockBean
	private CouponService couponService;

	@MockBean
	private CouponStripMapper couponStripMapper;

	private static final UUID COUPON_ID = UUID.randomUUID();

	private UserPrincipal customerPrincipal;

	@BeforeEach
	void setUp() {
		customerPrincipal = UserPrincipal.create(TestConstants.CUSTOMER_ID, "Customer User", "customer@test.com",
				"img.png", List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")), false);
	}

	private Coupon buildCoupon() {
		return Coupon.builder().id(COUPON_ID).code("FAIXA10").type(Coupon.CouponType.PERCENTAGE)
				.value(new java.math.BigDecimal("10")).active(true).build();
	}

	private CouponStripResponse buildResponse(boolean enabled, Coupon coupon) {
		CouponStripCouponResponse couponResponse = coupon == null ? null
				: new CouponStripCouponResponse(coupon.getId(), coupon.getCode(), "PERCENTAGE", coupon.getValue(),
						coupon.getMinPurchaseValue(), coupon.getEndDate());
		return new CouponStripResponse(enabled, couponResponse);
	}

	@Test
	@DisplayName("GET /api/catalog/coupons/strip - Anônimo recebe o estado da faixa")
	void getPublicStripShouldAllowAnonymous() throws Exception {
		when(couponStripService.getStrip()).thenReturn(CouponStrip.create(true, COUPON_ID));
		when(couponStripService.findStripCoupon()).thenReturn(Optional.of(buildCoupon()));
		when(couponStripMapper.toResponse(any(CouponStrip.class), any()))
				.thenReturn(buildResponse(true, buildCoupon()));

		mockMvc.perform(get("/api/catalog/coupons/strip")).andExpect(status().isOk())
				.andExpect(jsonPath("$.enabled").value(true))
				.andExpect(jsonPath("$.coupon.code").value("FAIXA10"));
	}

	@Test
	@DisplayName("GET /api/catalog/coupons/strip - Faixa desligada devolve cupom nulo")
	void getPublicStripWhenDisabled() throws Exception {
		when(couponStripService.getStrip()).thenReturn(CouponStrip.create(false, null));
		when(couponStripService.findStripCoupon()).thenReturn(Optional.empty());
		when(couponStripMapper.toResponse(any(CouponStrip.class), any())).thenReturn(buildResponse(false, null));

		mockMvc.perform(get("/api/catalog/coupons/strip")).andExpect(status().isOk())
				.andExpect(jsonPath("$.enabled").value(false))
				.andExpect(jsonPath("$.coupon").doesNotExist());
	}

	@Test
	@DisplayName("Security - GET /api/admin/marketing/coupon-strip - Anônimo é barrado")
	void getAdminStripShouldDenyAnonymous() throws Exception {
		mockMvc.perform(get("/api/admin/marketing/coupon-strip")).andExpect(status().isUnauthorized());

		verify(couponStripService, never()).getStrip();
	}

	@Test
	@DisplayName("Security - GET /api/admin/marketing/coupon-strip - CUSTOMER recebe 403")
	void getAdminStripShouldDenyCustomer() throws Exception {
		mockMvc.perform(get("/api/admin/marketing/coupon-strip").with(user(customerPrincipal)))
				.andExpect(status().isForbidden());

		verify(couponStripService, never()).getStrip();
	}

	@Test
	@WithMockUser(username = "admin", roles = { "ADMIN" })
	@DisplayName("GET /api/admin/marketing/coupon-strip - ADMIN recebe o estado da faixa")
	void getAdminStripShouldAllowAdmin() throws Exception {
		when(couponStripService.getStrip()).thenReturn(CouponStrip.create(true, COUPON_ID));
		when(couponStripMapper.toResponse(any(CouponStrip.class), any()))
				.thenReturn(buildResponse(true, buildCoupon()));

		mockMvc.perform(get("/api/admin/marketing/coupon-strip")).andExpect(status().isOk())
				.andExpect(jsonPath("$.enabled").value(true));
	}

	@Test
	@WithMockUser(username = "admin", roles = { "ADMIN" })
	@DisplayName("PUT /api/admin/marketing/coupon-strip - ADMIN liga a faixa com cupom")
	void updateAdminStripShouldAllowAdmin() throws Exception {
		when(couponStripService.updateStrip(anyBoolean(), eq(COUPON_ID))).thenReturn(CouponStrip.create(true, COUPON_ID));
		when(couponService.findById(COUPON_ID)).thenReturn(Optional.of(buildCoupon()));
		when(couponStripMapper.toResponse(any(CouponStrip.class), any()))
				.thenReturn(buildResponse(true, buildCoupon()));

		mockMvc.perform(put("/api/admin/marketing/coupon-strip").with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"enabled\":true,\"couponId\":\"" + COUPON_ID + "\"}")).andExpect(status().isOk())
				.andExpect(jsonPath("$.enabled").value(true))
				.andExpect(jsonPath("$.coupon.code").value("FAIXA10"));

		verify(couponStripService).updateStrip(true, COUPON_ID);
	}

	@Test
	@WithMockUser(username = "admin", roles = { "ADMIN" })
	@DisplayName("PUT /api/admin/marketing/coupon-strip - Cupom inexistente devolve 404")
	void updateAdminStripWithUnknownCoupon() throws Exception {
		when(couponStripService.updateStrip(anyBoolean(), eq(COUPON_ID)))
				.thenThrow(new NotFoundException("Cupom não encontrado."));

		mockMvc.perform(put("/api/admin/marketing/coupon-strip").with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"enabled\":true,\"couponId\":\"" + COUPON_ID + "\"}"))
				.andExpect(status().isNotFound());
	}

	@Test
	@WithMockUser(username = "admin", roles = { "ADMIN" })
	@DisplayName("PUT /api/admin/marketing/coupon-strip - enabled ausente devolve 422")
	void updateAdminStripWithoutEnabled() throws Exception {
		mockMvc.perform(put("/api/admin/marketing/coupon-strip").with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"couponId\":null}")).andExpect(status().isUnprocessableEntity());

		verify(couponStripService, never()).updateStrip(anyBoolean(), any());
	}

	@Test
	@DisplayName("Security - PUT /api/admin/marketing/coupon-strip - Anônimo é barrado")
	void updateAdminStripShouldDenyAnonymous() throws Exception {
		mockMvc.perform(put("/api/admin/marketing/coupon-strip").with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"enabled\":true,\"couponId\":null}")).andExpect(status().isUnauthorized());

		verify(couponStripService, never()).updateStrip(anyBoolean(), any());
	}

	@Test
	@DisplayName("Security - PUT /api/admin/marketing/coupon-strip - CUSTOMER recebe 403")
	void updateAdminStripShouldDenyCustomer() throws Exception {
		mockMvc.perform(put("/api/admin/marketing/coupon-strip").with(user(customerPrincipal)).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content("{\"enabled\":true,\"couponId\":null}"))
				.andExpect(status().isForbidden());

		verify(couponStripService, never()).updateStrip(anyBoolean(), any());
	}
}

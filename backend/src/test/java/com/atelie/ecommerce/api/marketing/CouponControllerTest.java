package com.atelie.ecommerce.api.marketing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.*;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import com.atelie.ecommerce.TestConstants;
import com.atelie.ecommerce.api.marketing.mapper.CouponMapper;
import com.atelie.ecommerce.application.dto.marketing.CouponValidationResponse;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.marketing.CouponService;
import com.atelie.ecommerce.domain.marketing.model.vo.CouponValidationResult;

/** DDT Tests for CouponController - Coupon Validation and Management */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CouponControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockBean
	private CouponService couponService;

	@MockBean
	private CouponMapper couponMapper;

	private UserPrincipal customerPrincipal;

	@BeforeEach
	void setUp() {
		customerPrincipal = UserPrincipal.create(TestConstants.CUSTOMER_ID, "Customer User", "customer@test.com",
				"img.png", List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")), false);
	}

	private void mockAuthentication(UserPrincipal principal) {
		Authentication auth = new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
		SecurityContextHolder.getContext().setAuthentication(auth);
	}

	private void clearAuthentication() {
		SecurityContextHolder.clearContext();
	}

	@Test
	@DisplayName("GET /api/catalog/coupons/me - Should return user coupons")
	void getMyCoupons_ShouldReturnCoupons() throws Exception {
		when(couponService.getMyCoupons(any(UUID.class), any(Pageable.class)))
				.thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 10), 0));

		mockMvc.perform(get("/api/catalog/coupons/me").with(user(customerPrincipal))).andExpect(status().isOk());

		verify(couponService, times(1)).getMyCoupons(eq(TestConstants.customerUuid()), any(Pageable.class));
	}

	static Stream<Arguments> couponValidationScenarios() {
		return Stream.of(
				Arguments.of("Happy Path - cupom válido 10%", "DESCONTO10", true, "Cupom válido.",
						new BigDecimal("10.00"), 90.0),
				Arguments.of("Cupom exclusivo de outro dono", "EXCLUSIVO", false, "Este cupom é exclusivo.",
						BigDecimal.ZERO, 100.0),
				Arguments.of("Cupom expirado", "EXPIRADO", false, "Este cupom expirou.", BigDecimal.ZERO, 100.0));
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("couponValidationScenarios")
	@DisplayName("POST /api/catalog/coupons/validations - serializa corpo e computa finalTotal = total − desconto")
	void validateCoupon_ShouldReturnCorrectResult(String description, String code, boolean valid, String message,
			BigDecimal discount, double expectedFinalTotal) throws Exception {
		BigDecimal total = new BigDecimal("100.00");
		CouponValidationResult result = valid ? CouponValidationResult.valid(null, discount)
				: CouponValidationResult.invalid(message);
		CouponValidationResponse response = new CouponValidationResponse(valid, message, null, discount,
				total.subtract(discount));

		when(couponService.validate(eq(code), eq(TestConstants.customerUuid()), eq(total), any(), any()))
				.thenReturn(result);
		// Captura o finalTotal que o controller passa ao mapper para provar a conta (total − desconto).
		ArgumentCaptor<BigDecimal> finalTotalCaptor = ArgumentCaptor.forClass(BigDecimal.class);
		when(couponMapper.toValidationResponse(eq(result), finalTotalCaptor.capture())).thenReturn(response);

		mockMvc.perform(post("/api/catalog/coupons/validations").with(user(customerPrincipal))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"code\":\"" + code + "\",\"total\":100.00,\"items\":[]}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.valid").value(valid))
				.andExpect(jsonPath("$.message").value(message))
				.andExpect(jsonPath("$.discountAmount").value(discount.doubleValue()))
				.andExpect(jsonPath("$.finalTotal").value(expectedFinalTotal));

		verify(couponService, times(1)).validate(eq(code), eq(TestConstants.customerUuid()), eq(total), any(), any());
		// O controller é responsável por essa conta — não o cliente nem o serviço.
		assertEquals(0, new BigDecimal(Double.toString(expectedFinalTotal)).compareTo(finalTotalCaptor.getValue()),
				description + " — finalTotal deve ser total − desconto");
	}

	@Test
	@DisplayName("GET /api/catalog/coupons/me - Anônimo recebe cupons públicos (fita de cupom)")
	void getMyCoupons_Unauthenticated_ShouldReturnPublicCoupons() throws Exception {
		clearAuthentication();
		when(couponService.getPublicCoupons(any(Pageable.class)))
				.thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 10), 0));

		mockMvc.perform(get("/api/catalog/coupons/me")).andExpect(status().isOk());

		verify(couponService, times(1)).getPublicCoupons(any(Pageable.class));
		verify(couponService, never()).getMyCoupons(any(), any());
	}

	@Test
	@DisplayName("Guest - POST /api/catalog/coupons/validations - anônimo valida cupom usando o e-mail do checkout")
	void validateCoupon_Unauthenticated_UsesGuestEmailIdentity() throws Exception {
		clearAuthentication();
		BigDecimal total = new BigDecimal("100.00");
		CouponValidationResult result = CouponValidationResult.valid(null, new BigDecimal("10.00"));
		CouponValidationResponse response = new CouponValidationResponse(true, "Cupom válido.", null,
				new BigDecimal("10.00"), new BigDecimal("90.00"));

		when(couponService.validate(eq("TEST"), isNull(), eq("visitante@test.com"), eq(total), any(), any()))
				.thenReturn(result);
		when(couponMapper.toValidationResponse(eq(result), any())).thenReturn(response);

		mockMvc.perform(post("/api/catalog/coupons/validations").contentType(MediaType.APPLICATION_JSON)
				.content("{\"code\":\"TEST\",\"total\":100.00,\"items\":[],\"customerEmail\":\"visitante@test.com\"}"))
				.andExpect(status().isOk()).andExpect(jsonPath("$.valid").value(true));

		// Visitante: a identidade é o e-mail do checkout — é ele que aplica o
		// limite "1x por usuário" sem conta.
		verify(couponService, times(1)).validate(eq("TEST"), isNull(), eq("visitante@test.com"), eq(total), any(),
				any());
		verify(couponService, never()).validate(any(), any(), any(), any(), any());
	}

	@Test
	@DisplayName("Integration - Coupon validation with empty items")
	void validateCoupon_ShouldHandleEmptyItems() throws Exception {
		CouponValidationResult result = mock(CouponValidationResult.class);
		when(result.valid()).thenReturn(true);
		when(result.discountAmount()).thenReturn(BigDecimal.TEN);

		CouponValidationResponse response = new CouponValidationResponse(true, "Valid coupon", null, BigDecimal.TEN,
				BigDecimal.valueOf(90));

        when(couponService.validate(any(), any(), any(), any(), any())).thenReturn(result);
		when(couponMapper.toValidationResponse(any(), any())).thenReturn(response);

		mockMvc.perform(post("/api/catalog/coupons/validations").with(user(customerPrincipal))
				.contentType(MediaType.APPLICATION_JSON).content("{\"code\":\"TEST\",\"total\":100.00,\"items\":[]}"))
				.andExpect(status().isOk()).andExpect(jsonPath("$.valid").value(true));
	}
}

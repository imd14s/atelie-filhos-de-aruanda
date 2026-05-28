package com.atelie.ecommerce.api.admin;

import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.math.BigDecimal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import com.atelie.ecommerce.domain.marketing.gateway.CouponGateway;
import com.atelie.ecommerce.domain.marketing.model.Coupon;
import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class AdminCouponControllerIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private CouponGateway gateway;

	@BeforeEach
	void setup() {
		gateway.deleteAll();
	}

        @Test
        @WithMockUser(username = "admin", roles = {"ADMIN"})
        void create_ShouldCreateCoupon() throws Exception {
                Coupon coupon = new Coupon();
                coupon.setCode("TEST10");
                coupon.setType(Coupon.CouponType.PERCENTAGE);
                coupon.setValue(BigDecimal.TEN);
                coupon.setUsageLimit(100);

                mockMvc.perform(post("/api/admin/marketing/coupons").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(coupon))).andExpect(status().isCreated())
                                .andExpect(jsonPath("$.code", is("TEST10")));
        }

        @Test
        @WithMockUser(username = "admin", roles = {"ADMIN"})
        void create_ShouldRejectPercentageOver25() throws Exception {
                Coupon coupon = new Coupon();
                coupon.setCode("PCT30");
                coupon.setType(Coupon.CouponType.PERCENTAGE);
                coupon.setValue(new BigDecimal("26"));
                coupon.setUsageLimit(100);

                mockMvc.perform(post("/api/admin/marketing/coupons").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(coupon))).andExpect(status().isUnprocessableEntity());
        }

        @Test
        @WithMockUser(username = "admin", roles = {"ADMIN"})
        void create_ShouldRejectFixedValueOver15() throws Exception {
                Coupon coupon = new Coupon();
                coupon.setCode("FIX20");
                coupon.setType(Coupon.CouponType.FIXED);
                coupon.setValue(new BigDecimal("16"));
                coupon.setUsageLimit(100);

                mockMvc.perform(post("/api/admin/marketing/coupons").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(coupon))).andExpect(status().isUnprocessableEntity());
        }

        @Test
        @WithMockUser(username = "admin", roles = {"ADMIN"})
        void create_ShouldAcceptPercentageExactly25() throws Exception {
                Coupon coupon = new Coupon();
                coupon.setCode("PCT25MAX");
                coupon.setType(Coupon.CouponType.PERCENTAGE);
                coupon.setValue(new BigDecimal("25"));
                coupon.setUsageLimit(100);

                mockMvc.perform(post("/api/admin/marketing/coupons").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(coupon))).andExpect(status().isCreated())
                                .andExpect(jsonPath("$.value", is(25)));
        }

        @Test
        @WithMockUser(username = "admin", roles = {"ADMIN"})
        void create_ShouldAcceptFixedValueExactly15() throws Exception {
                Coupon coupon = new Coupon();
                coupon.setCode("FIX15MAX");
                coupon.setType(Coupon.CouponType.FIXED);
                coupon.setValue(new BigDecimal("15"));
                coupon.setUsageLimit(100);

                mockMvc.perform(post("/api/admin/marketing/coupons").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(coupon))).andExpect(status().isCreated())
                                .andExpect(jsonPath("$.value", is(15)));
        }

        @Test
        @WithMockUser(username = "admin", roles = {"ADMIN"})
        void create_ShouldRejectZeroValue() throws Exception {
                Coupon coupon = new Coupon();
                coupon.setCode("ZEROVAL");
                coupon.setType(Coupon.CouponType.PERCENTAGE);
                coupon.setValue(BigDecimal.ZERO);
                coupon.setUsageLimit(100);

                mockMvc.perform(post("/api/admin/marketing/coupons").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(coupon))).andExpect(status().isUnprocessableEntity());
        }

        @Test
        @WithMockUser(username = "admin", roles = {"ADMIN"})
        void getAll_ShouldReturnCoupons() throws Exception {
                mockMvc.perform(get("/api/admin/marketing/coupons")).andExpect(status().isOk());
        }
}

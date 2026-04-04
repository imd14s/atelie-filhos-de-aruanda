package com.atelie.ecommerce.api.admin;

import com.atelie.ecommerce.domain.marketing.model.Coupon;
import com.atelie.ecommerce.domain.marketing.gateway.CouponGateway;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.*;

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
    @WithMockUser(username = "admin", roles = { "ADMIN" })
    void create_ShouldCreateCoupon() throws Exception {
        Coupon coupon = new Coupon();
        coupon.setCode("TEST10");
        coupon.setType(Coupon.CouponType.PERCENTAGE);
        coupon.setValue(BigDecimal.TEN);
        coupon.setUsageLimit(100);

        mockMvc.perform(post("/api/admin/marketing/coupons")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(coupon)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code", is("TEST10")));
    }

    @Test
    @WithMockUser(username = "admin", roles = { "ADMIN" })
    void getAll_ShouldReturnCoupons() throws Exception {
        mockMvc.perform(get("/api/admin/marketing/coupons"))
                .andExpect(status().isOk());
    }
}

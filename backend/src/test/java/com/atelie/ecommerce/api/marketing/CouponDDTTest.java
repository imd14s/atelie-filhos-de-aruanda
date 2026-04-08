package com.atelie.ecommerce.api.marketing;

import com.atelie.ecommerce.application.dto.marketing.CouponValidationRequest;
import com.atelie.ecommerce.application.service.marketing.CouponService;
import com.atelie.ecommerce.domain.marketing.model.vo.CouponValidationResult;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithMockUser(username = "user")
public class CouponDDTTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private CouponService couponService;

    private static Stream<Arguments> provideCouponScenarios() {
        return Stream.of(
            // Scenario 1: Valid coupon
            Arguments.of(
                "VALEVINTE", new BigDecimal("100.00"), 
                new CouponValidationResult(true, "Cupom válido.", null, new BigDecimal("20.00")),
                200, 80.0
            ),
            // Scenario 2: Invalid coupon
            Arguments.of(
                "INVALIDO", new BigDecimal("100.00"), 
                CouponValidationResult.invalid("Cupom inválido"),
                200, 100.0
            )
        );
    }

    @ParameterizedTest
    @MethodSource("provideCouponScenarios")
    void validateCoupon_DDT(String code, BigDecimal total, CouponValidationResult result, 
                           int expectedHttpStatus, double expectedFinalTotal) throws Exception {
        
        com.atelie.ecommerce.application.security.UserPrincipal userPrincipal = new com.atelie.ecommerce.application.security.UserPrincipal(
                UUID.randomUUID().toString(), "Test User", "test@example.com", "password", null, true, 
                List.of(), false, null, null, null, null, null
        );

        when(couponService.validate(eq(code), any(), eq(total), any()))
            .thenReturn(result);

        CouponValidationRequest request = new CouponValidationRequest(code, total, List.of());

        mockMvc.perform(post("/api/catalog/coupons/validations")
                .with(user(userPrincipal))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().is(expectedHttpStatus))
                .andExpect(jsonPath("$.valid").value(result.valid()))
                .andExpect(jsonPath("$.finalTotal").value(expectedFinalTotal));
    }
}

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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.*;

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
            // COUP_CF_01: Valid coupon - standard validation (20% discount)
            Arguments.of(
                "VALEVINTE", new BigDecimal("100.00"), 
                new CouponValidationResult(true, "Cupom válido.", null, new BigDecimal("20.00")),
                200, 80.0
            ),
            // COUP_CF_02: Fixed amount coupon
            Arguments.of(
                "FIXED15", new BigDecimal("50.00"), 
                new CouponValidationResult(true, "Cupom fixo válido.", null, new BigDecimal("15.00")),
                200, 35.0
            ),
            // COUP_FE_01: Discount > 100% - error
            Arguments.of(
                "OVER100", new BigDecimal("50.00"), 
                CouponValidationResult.invalid("Desconto não pode ser maior que 100%"),
                200, 50.0
            ),
            // COUP_FE_02: Expired date - error
            Arguments.of(
                "EXPIRED", new BigDecimal("100.00"), 
                CouponValidationResult.invalid("Cupom expirado"),
                200, 100.0
            ),
            // COUP_BC_01: Minimum purchase amount not reached
            Arguments.of(
                "MIN100", new BigDecimal("80.00"), 
                CouponValidationResult.invalid("Valor mínimo de compra não atingido"),
                200, 80.0
            ),
            // COUP_BC_02: Usage limit reached
            Arguments.of(
                "LIMITED", new BigDecimal("50.00"), 
                CouponValidationResult.invalid("Limite de uso atingido"),
                200, 50.0
            ),
            // Edge case: Zero total amount
            Arguments.of(
                "ZERODISC", new BigDecimal("0.00"), 
                CouponValidationResult.invalid("Valor total deve ser positivo"),
                200, 0.0
            ),
            // Edge case: Very high total amount
            Arguments.of(
                "HIGHVAL", new BigDecimal("999999.99"), 
                new CouponValidationResult(true, "Cupom válido.", null, new BigDecimal("199999.99")),
                200, 800000.0
            ),
            // COUP_SA_01: Invalid coupon code format
            Arguments.of(
                "INV@LID", new BigDecimal("100.00"), 
                CouponValidationResult.invalid("Código inválido"),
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

        var resultActions = mockMvc.perform(post("/api/catalog/coupons/validations")
                .with(user(userPrincipal))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().is(expectedHttpStatus))
                .andExpect(jsonPath("$.valid").value(result.valid()))
                .andExpect(jsonPath("$.finalTotal").value(expectedFinalTotal));

        // Additional assertions based on scenario
        if (result.valid()) {
            resultActions.andExpect(jsonPath("$.discountAmount").exists());
        } else {
            resultActions.andExpect(jsonPath("$.message").exists());
        }
    }
}

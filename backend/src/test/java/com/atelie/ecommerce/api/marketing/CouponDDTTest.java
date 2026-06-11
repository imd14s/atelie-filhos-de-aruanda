package com.atelie.ecommerce.api.marketing;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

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

import com.atelie.ecommerce.application.dto.marketing.CouponValidationRequest;
import com.atelie.ecommerce.application.service.marketing.CouponService;
import com.atelie.ecommerce.domain.marketing.model.vo.CouponValidationResult;
import com.fasterxml.jackson.databind.ObjectMapper;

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

	// Este é um teste de SERIALIZAÇÃO do controller: o CouponService é @MockBean,
	// então a validação de regras de negócio NÃO roda aqui (isso é coberto por
	// CouponServiceDDTTest, contra o serviço real). O que este teste trava é:
	//   (1) o endpoint sempre responde 200 — cupom inválido vem como valid=false no corpo,
	//       nunca como erro HTTP;
	//   (2) o controller calcula finalTotal = total − discountAmount (a conta do mapper);
	//   (3) valid/message/discountAmount são serializados fielmente.
	// As mensagens usadas são as MENSAGENS REAIS do CouponService (não regras inventadas).
	private static Stream<Arguments> provideCouponScenarios() {
		return Stream.of(
				// [CF] cupom percentual válido: 20% de 100 → desconto 20,00 → final 80,00
				Arguments.of("VALEVINTE", new BigDecimal("100.00"),
						CouponValidationResult.valid(null, new BigDecimal("20.00")), 80.0),
				// [CF] cupom fixo válido: R$15 sobre 50 → final 35,00
				Arguments.of("FIXED15", new BigDecimal("50.00"),
						CouponValidationResult.valid(null, new BigDecimal("15.00")), 35.0),
				// [FE] cupom expirado (mensagem real do CouponService) → desconto 0 → final = total
				Arguments.of("EXPIRADO", new BigDecimal("100.00"),
						CouponValidationResult.invalid("Este cupom expirou."), 100.0),
				// [BC] valor mínimo não atingido (mensagem real) → final = total
				Arguments.of("MIN100", new BigDecimal("80.00"),
						CouponValidationResult.invalid("Valor mínimo para este cupom: R$ 100"), 80.0),
				// [BC] limite de uso atingido (mensagem real) → final = total
				Arguments.of("LIMITADO", new BigDecimal("50.00"),
						CouponValidationResult.invalid("Este cupom atingiu o limite de uso."), 50.0),
				// [BC] desconto excede o teto (mensagem real do cap) → final = total
				Arguments.of("ACIMA", new BigDecimal("100.00"),
						CouponValidationResult.invalid("Desconto excede o limite máximo de 25% do subtotal."), 100.0),
				// [SA] cupom exclusivo de outro dono (mensagem real) → final = total
				Arguments.of("EXCLUSIVO", new BigDecimal("100.00"),
						CouponValidationResult.invalid("Este cupom é exclusivo."), 100.0),
				// [SA] limite por usuário atingido (mensagem real) → final = total
				Arguments.of("PORUSER", new BigDecimal("50.00"),
						CouponValidationResult.invalid("Você atingiu o limite de uso deste cupom."), 50.0));
	}

	@ParameterizedTest
	@MethodSource("provideCouponScenarios")
	void validateCoupon_DDT(String code, BigDecimal total, CouponValidationResult result, double expectedFinalTotal)
			throws Exception {

		com.atelie.ecommerce.application.security.UserPrincipal userPrincipal = new com.atelie.ecommerce.application.security.UserPrincipal(
				UUID.randomUUID().toString(), "Test User", "test@example.com", "password", null, true, List.of(), false,
				null, null, null, null, null);

        when(couponService.validate(eq(code), any(), eq(total), any(), any())).thenReturn(result);

        CouponValidationRequest request = new CouponValidationRequest(code, total, List.of(), null);

		var resultActions = mockMvc
				.perform(post("/api/catalog/coupons/validations").with(user(userPrincipal)).with(csrf())
						.contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request)))
				// Invariante: business-invalid também responde 200 (resultado no corpo, não erro HTTP).
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.valid").value(result.valid()))
				.andExpect(jsonPath("$.discountAmount").value(result.discountAmount().doubleValue()))
				.andExpect(jsonPath("$.finalTotal").value(expectedFinalTotal));

		if (!result.valid()) {
			// Cupom inválido: mensagem real preservada e desconto zerado (final == total).
			resultActions.andExpect(jsonPath("$.message").value(result.message()))
					.andExpect(jsonPath("$.discountAmount").value(0.0));
		}
	}
}

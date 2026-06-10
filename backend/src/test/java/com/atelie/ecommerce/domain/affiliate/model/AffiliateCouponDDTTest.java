package com.atelie.ecommerce.domain.affiliate.model;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * DDT Tests for AffiliateCoupon domain model.
 *
 * <p>
 * Tests cover:
 *
 * <ul>
 * <li>Happy path scenarios (CF - Caminho Feliz)
 * <li>Boundary cases (BC - Boundary Cases)
 * <li>Security tests (SI - Security/Injection)
 * <li>Error cases (FE - Falhas de Erro)
 * </ul>
 */
class AffiliateCouponDDTTest {

	@Nested
	@DisplayName("Criacao de AffiliateCoupon")
	class CreateAffiliateCoupon {

		@ParameterizedTest
		@MethodSource("provideValidScenarios")
		@DisplayName("[CF] {0}")
		void createValidAffiliateCoupon(CouponScenario scenario) {
        AffiliateCoupon coupon = AffiliateCoupon.builder().id(scenario.id()).affiliateId(scenario.affiliateId())
                .code(scenario.code()).active(scenario.active()).usedCount(scenario.usedCount())
                .usageLimitPerUser(scenario.usageLimitPerUser()).discountPercentage(scenario.discountPercentage())
                .createdAt(scenario.createdAt()).updatedAt(scenario.updatedAt()).build();

        assertEquals(scenario.id(), coupon.getId());
        assertEquals(scenario.affiliateId(), coupon.getAffiliateId());
        assertEquals(scenario.code(), coupon.getCode());
        assertEquals(scenario.discountPercentage(), coupon.getDiscountPercentage());
        // Além do round-trip do builder, exercita a regra de negócio: todos esses
        // descontos (0%–5%) são válidos pela política de afiliado.
        assertTrue(AffiliateCoupon.isValidDiscountPercentage(coupon.getDiscountPercentage()),
                "desconto entre 0% e 5% deve ser aceito pela regra de afiliado");
        assertFalse(AffiliateCoupon.exceedsMaxDiscount(coupon.getDiscountPercentage()),
                "desconto dentro do limite não pode acusar excesso");
		}

		static Stream<CouponScenario> provideValidScenarios() {
        LocalDateTime now = LocalDateTime.now();
        return Stream.of(
                new CouponScenario("T01: Cupom com desconto padrao 5%", UUID.randomUUID(), UUID.randomUUID(),
                        "TESTCODE", true, 0, null, new BigDecimal("5.00"), now, now),
                new CouponScenario("T02: Cupom com desconto minimo 0%", UUID.randomUUID(), UUID.randomUUID(),
                        "TESTCODE", true, 0, null, new BigDecimal("0.00"), now, now),
                new CouponScenario("T03: Cupom com desconto 2.5%", UUID.randomUUID(), UUID.randomUUID(),
                        "TESTCODE", true, 0, null, new BigDecimal("2.50"), now, now),
                new CouponScenario("T04: Cupom com desconto 1%", UUID.randomUUID(), UUID.randomUUID(),
                        "TESTCODE", true, 0, null, new BigDecimal("1.00"), now, now));
		}

        record CouponScenario(String description, UUID id, UUID affiliateId, String code, Boolean active,
                Integer usedCount, Integer usageLimitPerUser, BigDecimal discountPercentage, LocalDateTime createdAt,
                LocalDateTime updatedAt) {
        }
	}

	@Nested
	@DisplayName("Validacao de Desconto Maximo")
	class DiscountValidation {

		@ParameterizedTest
		@MethodSource("provideDiscountValidationScenarios")
		@DisplayName("[CF/BC] {0}")
		void validateDiscountPercentage(DiscountScenario scenario) {
			boolean result = AffiliateCoupon.isValidDiscountPercentage(scenario.percentage());
			assertEquals(scenario.valid(), result);
		}

		static Stream<DiscountScenario> provideDiscountValidationScenarios() {
			return Stream.of(new DiscountScenario("T05: Desconto 0% (valido)", new BigDecimal("0.00"), true),
					new DiscountScenario("T06: Desconto 1% (valido)", new BigDecimal("1.00"), true),
					new DiscountScenario("T07: Desconto 2.5% (valido)", new BigDecimal("2.50"), true),
					new DiscountScenario("T08: Desconto 5% (valido - max)", new BigDecimal("5.00"), true),
					new DiscountScenario("T09: Desconto 6% (invalido)", new BigDecimal("6.00"), false),
					new DiscountScenario("T10: Desconto 10% (invalido)", new BigDecimal("10.00"), false),
					new DiscountScenario("T11: Desconto negativo (invalido)", new BigDecimal("-1.00"), false),
					new DiscountScenario("T12: Desconto nulo (invalido)", null, false));
		}

		record DiscountScenario(String description, BigDecimal percentage, boolean valid) {
		}

		@ParameterizedTest
		@MethodSource("provideExceedsMaxScenarios")
		@DisplayName("[BC] {0}")
		void testExceedsMaxDiscount(ExceedsScenario scenario) {
			boolean result = AffiliateCoupon.exceedsMaxDiscount(scenario.percentage());
			assertEquals(scenario.exceeds(), result);
		}

		static Stream<ExceedsScenario> provideExceedsMaxScenarios() {
			return Stream.of(new ExceedsScenario("T13: 4% nao excede max", new BigDecimal("4.00"), false),
					new ExceedsScenario("T14: 5% nao excede max (limite)", new BigDecimal("5.00"), false),
					new ExceedsScenario("T15: 5.01% excede max", new BigDecimal("5.01"), true),
					new ExceedsScenario("T16: 10% excede max", new BigDecimal("10.00"), true),
					new ExceedsScenario("T17: null nao excede", null, false));
		}

		record ExceedsScenario(String description, BigDecimal percentage, boolean exceeds) {
		}
	}

	@Nested
	@DisplayName("Constantes e Metodos Estaticos")
	class ConstantsAndStaticMethods {

		@Test
		@DisplayName("[CF] T18: MAX_DISCOUNT_PERCENTAGE e 5%")
		void maxDiscountPercentageIsCorrect() {
			assertEquals(new BigDecimal("5.00"), AffiliateCoupon.MAX_DISCOUNT_PERCENTAGE);
		}

        @Test
        @DisplayName("[CF] T19: defaultDiscountPercentage retorna 5%")
        void defaultDiscountPercentageReturnsMax() {
            assertEquals(new BigDecimal("5.00"), AffiliateCoupon.defaultDiscountPercentage());
        }

        @Test
        @DisplayName("[BC] T19b: isValidDiscountPercentage boundary at exactly max")
        void isValidDiscountPercentageAtBoundary() {
            assertTrue(AffiliateCoupon.isValidDiscountPercentage(AffiliateCoupon.MAX_DISCOUNT_PERCENTAGE));
            assertFalse(AffiliateCoupon.isValidDiscountPercentage(new BigDecimal("5.01")));
        }
	}

	@Nested
	@DisplayName("Seguranca - tratamento do código")
	class SecurityValidation {

		/**
		 * O modelo de domínio NÃO sanitiza o código — ele o guarda verbatim. A defesa
		 * contra XSS/SQLi acontece em camadas acima (escape no render, bind param no
		 * JPA). Este teste documenta esse contrato: um payload malicioso é armazenado
		 * sem ser alterado/escapado pela entidade (não há "limpeza" silenciosa que dê
		 * falsa sensação de segurança no domínio).
		 */
		@Test
		@DisplayName("[SI] T20: código é guardado verbatim (sanitização é responsabilidade da borda)")
		void codeIsStoredVerbatim_noDomainLevelSanitization() {
			String xssPayload = "<script>alert('xss')</script>";
			String sqliPayload = "' OR '1'='1";

			AffiliateCoupon xssCoupon = AffiliateCoupon.builder().id(UUID.randomUUID()).affiliateId(UUID.randomUUID())
					.code(xssPayload).active(true).usedCount(0).usageLimitPerUser(null)
					.discountPercentage(new BigDecimal("5.00")).build();
			AffiliateCoupon sqliCoupon = AffiliateCoupon.builder().id(UUID.randomUUID()).affiliateId(UUID.randomUUID())
					.code(sqliPayload).discountPercentage(new BigDecimal("5.00")).build();

			assertEquals(xssPayload, xssCoupon.getCode(),
					"a entidade não deve escapar/alterar o code — sanitização é da camada de borda");
			assertEquals(sqliPayload, sqliCoupon.getCode(),
					"código com aspas é armazenado verbatim; o JPA usa bind param, não concatenação");
		}
	}

	@Nested
	@DisplayName("Edge Cases e Boundary Cases")
	class EdgeCases {

		@ParameterizedTest
		@MethodSource("provideBoundaryScenarios")
		@DisplayName("[BC] {0}")
		void boundaryTests(BoundaryScenario scenario) {
            AffiliateCoupon coupon = AffiliateCoupon.builder().id(scenario.id()).affiliateId(scenario.affiliateId())
                    .code(scenario.code()).active(scenario.active()).usedCount(scenario.usedCount())
                    .usageLimitPerUser(scenario.usageLimitPerUser()).discountPercentage(scenario.discountPercentage())
                    .build();

			assertEquals(scenario.id(), coupon.getId());
			assertEquals(scenario.discountPercentage(), coupon.getDiscountPercentage());
			// Além do round-trip, trava a regra na micro-fronteira: 5.00000001 (> 5.00)
			// deve ser rejeitado; 5.00 e 0.00 aceitos.
			assertEquals(scenario.expectedValidDiscount(),
					AffiliateCoupon.isValidDiscountPercentage(coupon.getDiscountPercentage()),
					"validade do desconto na fronteira: " + scenario.discountPercentage());
		}

        static Stream<BoundaryScenario> provideBoundaryScenarios() {
            return Stream.of(
                    new BoundaryScenario("T21: Limite exato 5.00 (válido)", UUID.randomUUID(), UUID.randomUUID(),
                            "TESTCODE", true, 0, null, new BigDecimal("5.00"), true),
                    new BoundaryScenario("T22: 5.00000001 logo acima do limite (inválido)", UUID.randomUUID(),
                            UUID.randomUUID(), "TESTCODE", true, 0, null, new BigDecimal("5.00000001"), false),
                    new BoundaryScenario("T23: Desconto zero (válido)", UUID.randomUUID(), UUID.randomUUID(), "TESTCODE",
                            true, 0, null, new BigDecimal("0.00"), true));
        }

        record BoundaryScenario(String description, UUID id, UUID affiliateId, String code, Boolean active,
                Integer usedCount, Integer usageLimitPerUser, BigDecimal discountPercentage,
                boolean expectedValidDiscount) {
        }

		@Test
		@DisplayName("[BC] T24: Todos os campos nulos")
		void allFieldsNull() {
        AffiliateCoupon coupon = AffiliateCoupon.builder().build();
            assertNull(coupon.getId());
            assertNull(coupon.getAffiliateId());
            assertNull(coupon.getCode());
            assertNull(coupon.getDiscountPercentage());
		}
	}

	@Nested
	@DisplayName("Testes de Imutabilidade e Metodos Basicos")
	class BasicMethods {

		@Test
		@DisplayName("[CF] T25: Builder cria objetos independentes")
		void builderCreatesIndependentObjects() {
			UUID affiliateId = UUID.randomUUID();
			AffiliateCoupon coupon1 = AffiliateCoupon.builder().affiliateId(affiliateId)
					.discountPercentage(new BigDecimal("3.00")).build();

			AffiliateCoupon coupon2 = AffiliateCoupon.builder().affiliateId(affiliateId)
					.discountPercentage(new BigDecimal("5.00")).build();

			assertNotEquals(coupon1.getDiscountPercentage(), coupon2.getDiscountPercentage());
		}

		@Test
		@DisplayName("[CF] T26: toString nao lanca excecao")
		void toStringWorks() {
			AffiliateCoupon coupon = AffiliateCoupon.builder().id(UUID.randomUUID())
					.discountPercentage(new BigDecimal("5.00")).build();

			assertNotNull(coupon.toString());
		}

		@Test
		@DisplayName("[CF] T27: equals e hashCode funcionam")
		void equalsAndHashCode() {
        UUID id = UUID.randomUUID();
            UUID affiliateId = UUID.randomUUID();
            String code = "TESTCODE";

            AffiliateCoupon coupon1 = AffiliateCoupon.builder().id(id).affiliateId(affiliateId).code(code)
                    .active(true).usedCount(0).usageLimitPerUser(null).build();

            AffiliateCoupon coupon2 = AffiliateCoupon.builder().id(id).affiliateId(affiliateId).code(code)
                    .active(true).usedCount(0).usageLimitPerUser(null).build();

			assertEquals(coupon1, coupon2);
			assertEquals(coupon1.hashCode(), coupon2.hashCode());
		}
	}
}

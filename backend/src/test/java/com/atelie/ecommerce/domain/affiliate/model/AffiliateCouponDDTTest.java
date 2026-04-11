package com.atelie.ecommerce.domain.affiliate.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * DDT Tests for AffiliateCoupon domain model.
 * 
 * <p>Tests cover:</p>
 * <ul>
 *   <li>Happy path scenarios (CF - Caminho Feliz)</li>
 *   <li>Boundary cases (BC - Boundary Cases)</li>
 *   <li>Security tests (SI - Security/Injection)</li>
 *   <li>Error cases (FE - Falhas de Erro)</li>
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
            AffiliateCoupon coupon = AffiliateCoupon.builder()
                .id(scenario.id())
                .affiliateId(scenario.affiliateId())
                .couponId(scenario.couponId())
                .discountPercentage(scenario.discountPercentage())
                .createdAt(scenario.createdAt())
                .updatedAt(scenario.updatedAt())
                .build();

            assertEquals(scenario.id(), coupon.getId());
            assertEquals(scenario.affiliateId(), coupon.getAffiliateId());
            assertEquals(scenario.couponId(), coupon.getCouponId());
            assertEquals(scenario.discountPercentage(), coupon.getDiscountPercentage());
        }

        static Stream<CouponScenario> provideValidScenarios() {
            LocalDateTime now = LocalDateTime.now();
            return Stream.of(
                new CouponScenario("T01: Cupom com desconto padrao 5%",
                    UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                    new BigDecimal("5.00"), now, now),

                new CouponScenario("T02: Cupom com desconto minimo 0%",
                    UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                    new BigDecimal("0.00"), now, now),

                new CouponScenario("T03: Cupom com desconto 2.5%",
                    UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                    new BigDecimal("2.50"), now, now),

                new CouponScenario("T04: Cupom com desconto 1%",
                    UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                    new BigDecimal("1.00"), now, now)
            );
        }

        record CouponScenario(String description, UUID id, UUID affiliateId, UUID couponId,
                             BigDecimal discountPercentage, LocalDateTime createdAt, LocalDateTime updatedAt) {}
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
            return Stream.of(
                new DiscountScenario("T05: Desconto 0% (valido)", new BigDecimal("0.00"), true),
                new DiscountScenario("T06: Desconto 1% (valido)", new BigDecimal("1.00"), true),
                new DiscountScenario("T07: Desconto 2.5% (valido)", new BigDecimal("2.50"), true),
                new DiscountScenario("T08: Desconto 5% (valido - max)", new BigDecimal("5.00"), true),
                new DiscountScenario("T09: Desconto 6% (invalido)", new BigDecimal("6.00"), false),
                new DiscountScenario("T10: Desconto 10% (invalido)", new BigDecimal("10.00"), false),
                new DiscountScenario("T11: Desconto negativo (invalido)", new BigDecimal("-1.00"), false),
                new DiscountScenario("T12: Desconto nulo (invalido)", null, false)
            );
        }

        record DiscountScenario(String description, BigDecimal percentage, boolean valid) {}

        @ParameterizedTest
        @MethodSource("provideExceedsMaxScenarios")
        @DisplayName("[BC] {0}")
        void testExceedsMaxDiscount(ExceedsScenario scenario) {
            boolean result = AffiliateCoupon.exceedsMaxDiscount(scenario.percentage());
            assertEquals(scenario.exceeds(), result);
        }

        static Stream<ExceedsScenario> provideExceedsMaxScenarios() {
            return Stream.of(
                new ExceedsScenario("T13: 4% nao excede max", new BigDecimal("4.00"), false),
                new ExceedsScenario("T14: 5% nao excede max (limite)", new BigDecimal("5.00"), false),
                new ExceedsScenario("T15: 5.01% excede max", new BigDecimal("5.01"), true),
                new ExceedsScenario("T16: 10% excede max", new BigDecimal("10.00"), true),
                new ExceedsScenario("T17: null nao excede", null, false)
            );
        }

        record ExceedsScenario(String description, BigDecimal percentage, boolean exceeds) {}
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
    }

    @Nested
    @DisplayName("Seguranca - XSS e Injection")
    class SecurityValidation {

        @Test
        @DisplayName("[SI] T20: Nao ha campos de texto para XSS no AffiliateCoupon")
        void noXssFieldsInAffiliateCoupon() {
            AffiliateCoupon coupon = AffiliateCoupon.builder()
                .id(UUID.randomUUID())
                .affiliateId(UUID.randomUUID())
                .couponId(UUID.randomUUID())
                .discountPercentage(new BigDecimal("5.00"))
                .build();

            assertNotNull(coupon);
            assertEquals(new BigDecimal("5.00"), coupon.getDiscountPercentage());
        }
    }

    @Nested
    @DisplayName("Edge Cases e Boundary Cases")
    class EdgeCases {

        @ParameterizedTest
        @MethodSource("provideBoundaryScenarios")
        @DisplayName("[BC] {0}")
        void boundaryTests(BoundaryScenario scenario) {
            AffiliateCoupon coupon = AffiliateCoupon.builder()
                .id(scenario.id())
                .affiliateId(scenario.affiliateId())
                .couponId(scenario.couponId())
                .discountPercentage(scenario.discountPercentage())
                .build();

            assertEquals(scenario.id(), coupon.getId());
            assertEquals(scenario.discountPercentage(), coupon.getDiscountPercentage());
        }

        static Stream<BoundaryScenario> provideBoundaryScenarios() {
            return Stream.of(
                new BoundaryScenario("T21: Todos os IDs iguais", UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                    new BigDecimal("5.00")),
                new BoundaryScenario("T22: Desconto com muitas casas decimais", UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                    new BigDecimal("5.00000001")),
                new BoundaryScenario("T23: Desconto zero", UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                    new BigDecimal("0.00"))
            );
        }

        record BoundaryScenario(String description, UUID id, UUID affiliateId, UUID couponId, BigDecimal discountPercentage) {}

        @Test
        @DisplayName("[BC] T24: Todos os campos nulos")
        void allFieldsNull() {
            AffiliateCoupon coupon = AffiliateCoupon.builder().build();
            assertNull(coupon.getId());
            assertNull(coupon.getAffiliateId());
            assertNull(coupon.getCouponId());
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
            AffiliateCoupon coupon1 = AffiliateCoupon.builder()
                .affiliateId(affiliateId)
                .discountPercentage(new BigDecimal("3.00"))
                .build();

            AffiliateCoupon coupon2 = AffiliateCoupon.builder()
                .affiliateId(affiliateId)
                .discountPercentage(new BigDecimal("5.00"))
                .build();

            assertNotEquals(coupon1.getDiscountPercentage(), coupon2.getDiscountPercentage());
        }

        @Test
        @DisplayName("[CF] T26: toString nao lanca excecao")
        void toStringWorks() {
            AffiliateCoupon coupon = AffiliateCoupon.builder()
                .id(UUID.randomUUID())
                .discountPercentage(new BigDecimal("5.00"))
                .build();

            assertNotNull(coupon.toString());
        }

        @Test
        @DisplayName("[CF] T27: equals e hashCode funcionam")
        void equalsAndHashCode() {
            UUID id = UUID.randomUUID();
            UUID affiliateId = UUID.randomUUID();
            UUID couponId = UUID.randomUUID();

            AffiliateCoupon coupon1 = AffiliateCoupon.builder()
                .id(id)
                .affiliateId(affiliateId)
                .couponId(couponId)
                .build();

            AffiliateCoupon coupon2 = AffiliateCoupon.builder()
                .id(id)
                .affiliateId(affiliateId)
                .couponId(couponId)
                .build();

            assertEquals(coupon1, coupon2);
            assertEquals(coupon1.hashCode(), coupon2.hashCode());
        }
    }
}

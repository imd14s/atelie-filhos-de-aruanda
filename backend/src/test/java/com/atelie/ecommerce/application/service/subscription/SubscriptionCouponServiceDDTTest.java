package com.atelie.ecommerce.application.service.subscription;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionCouponEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionPlanEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.repository.JpaSubscriptionCouponRepository;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SubscriptionCouponServiceDDTTest {

    @Mock
    private JpaSubscriptionCouponRepository couponRepository;

    @InjectMocks
    private SubscriptionCouponService service;

    /**
     * Builds a real (non-mock) SubscriptionCouponEntity so the production
     * {@link SubscriptionCouponEntity#isValid()} runs for real — the service
     * branches on it, so mocking isValid() would test the test's own copy of the
     * rule, not the code under test.
     */
    private static SubscriptionCouponEntity coupon(String code, boolean active, Integer maxUsageCount,
            Integer usageCount, LocalDateTime expiresAt, BigDecimal discountPercentage) {
        return SubscriptionCouponEntity.builder()
                .subscriptionCouponId(UUID.randomUUID())
                .code(code)
                .active(active)
                .maxUsageCount(maxUsageCount)
                .usageCount(usageCount)
                .expiresAt(expiresAt)
                .discountPercentage(discountPercentage)
                .discountFixed(null)
                .build();
    }

    record ValidateCouponScenario(String description, String code, UUID subscriptionId,
            UUID targetSubscriptionId, boolean couponExists, boolean isActive,
            Integer maxUsageCount, Integer usageCount, LocalDateTime expiresAt,
            boolean isValidExpected, String expectedMessageContains) {
    }

    @Nested
    @DisplayName("Validação de Cupons de Assinatura - DDT")
    class ValidateCouponBatch {

        @ParameterizedTest(name = "{0}")
        @MethodSource("provideValidateCouponScenarios")
        void validateCoupon_Scenarios(ValidateCouponScenario scenario) {
            UUID subscriptionId = scenario.targetSubscriptionId() != null
                    ? scenario.targetSubscriptionId()
                    : UUID.randomUUID();

            if (scenario.couponExists()) {
                // Real entity → production isValid() decides expiry/usage/active.
                SubscriptionCouponEntity coupon = coupon(scenario.code(), scenario.isActive(),
                        scenario.maxUsageCount(), scenario.usageCount(), scenario.expiresAt(),
                        new BigDecimal("10.00"));
                when(couponRepository.findByCodeAndSubscriptionId(scenario.code(), subscriptionId))
                        .thenReturn(Optional.of(coupon));
            } else {
                when(couponRepository.findByCodeAndSubscriptionId(anyString(), any(UUID.class)))
                        .thenReturn(Optional.empty());
            }

            UUID calledSubscriptionId = scenario.targetSubscriptionId() != null
                    ? subscriptionId : scenario.subscriptionId();
            SubscriptionCouponService.CouponValidationResult result = service.validateCoupon(
                    scenario.code(), calledSubscriptionId);

            assertNotNull(result);

            if (scenario.isValidExpected()) {
                assertTrue(result.valid(), "Expected valid coupon but got: " + result.message());
                // Valid path must surface the entity discount (the "conta"), not a mocked value.
                assertEquals(0, new BigDecimal("10.00").compareTo(result.discountPercentage()),
                        "cupom válido deve retornar o desconto real da entidade (10%)");
            } else {
                assertFalse(result.valid(), "Expected invalid coupon");
                if (scenario.expectedMessageContains() != null) {
                    assertTrue(result.message().contains(scenario.expectedMessageContains()),
                            "Message should contain: " + scenario.expectedMessageContains());
                }
            }

            // Injection-safety at the unit level: the (possibly malicious) code is passed
            // verbatim to the repository as a bound parameter — never string-interpolated.
            verify(couponRepository).findByCodeAndSubscriptionId(eq(scenario.code()), eq(calledSubscriptionId));
        }

        static Stream<ValidateCouponScenario> provideValidateCouponScenarios() {
            UUID sub1 = UUID.randomUUID();
            UUID sub2 = UUID.randomUUID();
            LocalDateTime now = LocalDateTime.now();
            LocalDateTime expiredDate = now.minusDays(1);
            LocalDateTime futureDate = now.plusDays(30);

            return Stream.of(
                new ValidateCouponScenario("T01: [CF] Validar cupom válido", "AFDA-ABCD1234", sub1, sub1,
                    true, true, 5, 0, futureDate, true, null),
                new ValidateCouponScenario("T02: [CF] Validar cupom no limite de uso (1 restante)", "AFDA-ABCD1235", sub1, sub1,
                    true, true, 1, 0, futureDate, true, null),
                new ValidateCouponScenario("T03: [FE] Cupom expirado", "AFDA-ABCD1236", sub1, sub1,
                    true, true, 5, 0, expiredDate, false, "expirado"),
                new ValidateCouponScenario("T04: [FE] Cupom com uso máximo atingido", "AFDA-ABCD1237", sub1, sub1,
                    true, true, 2, 2, futureDate, false, "utilizado"),
                new ValidateCouponScenario("T05: [FE] Cupom inativo", "AFDA-ABCD1238", sub1, sub1,
                    true, false, 5, 0, futureDate, false, "inativo"),
                new ValidateCouponScenario("T06: [FE] Cupom inexistente", "AFDA-UNKNOWN", sub1, sub1,
                    false, true, 5, 0, futureDate, false, "não encontrado"),
                new ValidateCouponScenario("T07: [BC] Cupom com uso máximo 1 já usado", "AFDA-ABCD1239", sub1, sub1,
                    true, true, 1, 1, futureDate, false, "utilizado"),
                new ValidateCouponScenario("T08: [SA] Cupom de outra assinatura (access denied)", "AFDA-ABCD1240", sub1, sub2,
                    false, true, 5, 0, futureDate, false, "não encontrado"),
                new ValidateCouponScenario("T09: [SI] SQL Injection no código é bound param (não encontrado)", "' OR '1'='1", sub1, sub1,
                    false, true, 5, 0, futureDate, false, "não encontrado"),
                new ValidateCouponScenario("T10: [SI] XSS no código é bound param (não encontrado)", "<script>alert('xss')</script>", sub1, sub1,
                    false, true, 5, 0, futureDate, false, "não encontrado"));
        }
    }

    record UseCouponScenario(String description, String code, UUID subscriptionId,
            UUID targetSubscriptionId, boolean couponExists, boolean isValid,
            Class<? extends Exception> expectedResult) {
    }

    @Nested
    @DisplayName("Uso de Cupons - DDT")
    class UseCouponBatch {

        @ParameterizedTest(name = "{0}")
        @MethodSource("provideUseCouponScenarios")
        void useCoupon_Scenarios(UseCouponScenario scenario) {
            UUID subscriptionId = scenario.targetSubscriptionId() != null
                    ? scenario.targetSubscriptionId()
                    : UUID.randomUUID();

            if (scenario.couponExists()) {
                // Real entity → markAsUsed()/isValid() run for real on the use path.
                LocalDateTime expiresAt = scenario.isValid() ? LocalDateTime.now().plusDays(30)
                        : LocalDateTime.now().minusDays(1);
                SubscriptionCouponEntity coupon = coupon(scenario.code(), true, 1, 0, expiresAt,
                        new BigDecimal("10.00"));
                when(couponRepository.findByCodeAndSubscriptionId(scenario.code(), subscriptionId))
                        .thenReturn(Optional.of(coupon));
                if (scenario.isValid()) {
                    when(couponRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
                }
            } else {
                when(couponRepository.findByCodeAndSubscriptionId(anyString(), any(UUID.class)))
                        .thenReturn(Optional.empty());
            }

            boolean result = service.useCoupon(scenario.code(),
                    scenario.targetSubscriptionId() != null ? subscriptionId : scenario.subscriptionId());

            if (scenario.couponExists() && scenario.isValid()) {
                assertTrue(result);
                verify(couponRepository).save(any());
            } else {
                assertFalse(result);
                verify(couponRepository, never()).save(any());
            }
        }

        static Stream<UseCouponScenario> provideUseCouponScenarios() {
            UUID sub1 = UUID.randomUUID();
            UUID sub2 = UUID.randomUUID();

            return Stream.of(
                new UseCouponScenario("T01: [CF] Usar cupom válido", "AFDA-ABCD1234", sub1, sub1,
                    true, true, null),
                new UseCouponScenario("T02: [FE] Usar cupom inexistente", "AFDA-UNKNOWN", sub1, sub1,
                    false, false, null),
                new UseCouponScenario("T03: [FE] Usar cupom inválido (expirado)", "AFDA-ABCD1235", sub1, sub1,
                    true, false, null),
                // [SA] cupom pertence a sub1, mas o caller passa sub2 → não encontrado nessa
                // assinatura → uso negado. (access denied de verdade, não sucesso.)
                new UseCouponScenario("T04: [SA] Usar cupom de outra assinatura é negado", "AFDA-ABCD1236", sub1, sub2,
                    false, false, null));
        }
    }

    record GetCouponsScenario(String description, UUID subscriptionId,
            boolean hasCoupons, Class<? extends Exception> expectedError) {
    }

    @Nested
    @DisplayName("Busca de Cupons - DDT")
    class GetCouponsBatch {

        @ParameterizedTest(name = "{0}")
        @MethodSource("provideGetCouponsScenarios")
        void getCouponsBySubscription_Scenarios(GetCouponsScenario scenario) {
            if (scenario.hasCoupons()) {
                SubscriptionCouponEntity coupon = coupon("AFDA-ABCD1234", true, 1, 0,
                        LocalDateTime.now().plusDays(30), new BigDecimal("10.00"));
                when(couponRepository.findBySubscriptionIdAndActiveTrue(scenario.subscriptionId()))
                        .thenReturn(List.of(coupon));
            } else {
                when(couponRepository.findBySubscriptionIdAndActiveTrue(any(UUID.class)))
                        .thenReturn(List.of());
            }

            List<SubscriptionCouponEntity> result = service.getCouponsBySubscription(scenario.subscriptionId());

            assertNotNull(result);
            if (scenario.hasCoupons()) {
                assertFalse(result.isEmpty());
            } else {
                assertTrue(result.isEmpty());
            }
        }

        static Stream<GetCouponsScenario> provideGetCouponsScenarios() {
            UUID sub1 = UUID.randomUUID();

            return Stream.of(
                new GetCouponsScenario("T01: [CF] Listar cupons ativos", sub1, true, null),
                new GetCouponsScenario("T02: [CF] Lista vazia (sem cupons)", sub1, false, null));
        }
    }

    record GenerateCouponsScenario(String description, SubscriptionEntity subscription,
            Class<? extends Exception> expectedError, int expectedCouponCount) {
    }

    @Nested
    @DisplayName("Geração de Cupons - DDT")
    class GenerateCouponsBatch {

        @ParameterizedTest(name = "{0}")
        @MethodSource("provideGenerateCouponsScenarios")
        void generateCoupons_Scenarios(GenerateCouponsScenario scenario) {
            if (scenario.subscription() != null) {
                SubscriptionPlanEntity plan = mock(SubscriptionPlanEntity.class);
                when(scenario.subscription().getPlan()).thenReturn(plan);
                when(plan.getCouponBundleCount()).thenReturn(scenario.expectedCouponCount() > 0 ? 3 : 0);
                when(plan.getCouponDiscountPercentage()).thenReturn(new BigDecimal("10.00"));
                when(plan.getCouponValidityDays()).thenReturn(30);

                when(couponRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));
            }

            List<SubscriptionCouponEntity> result = service.generateCouponsForSubscription(scenario.subscription());

            assertNotNull(result);
            assertEquals(scenario.expectedCouponCount(), result.size());

            // Não basta a contagem: cada cupom gerado deve sair com o desconto do plano (10%),
            // validade do plano (30 dias) e maxUsageCount=1, ativo — a "conta" da geração.
            for (SubscriptionCouponEntity generated : result) {
                assertEquals(0, new BigDecimal("10.00").compareTo(generated.getDiscountPercentage()),
                        "cupom gerado deve herdar o desconto do plano");
                assertEquals(30, generated.getValidityDays(), "cupom gerado deve herdar a validade do plano");
                assertEquals(1, generated.getMaxUsageCount(), "cupom de assinatura nasce com 1 uso");
                assertTrue(generated.getActive(), "cupom gerado nasce ativo");
                assertNotNull(generated.getCode(), "cupom gerado deve ter código");
            }
        }

        static Stream<GenerateCouponsScenario> provideGenerateCouponsScenarios() {
            SubscriptionEntity sub = mock(SubscriptionEntity.class);
            SubscriptionPlanEntity plan = mock(SubscriptionPlanEntity.class);
            lenient().when(sub.getPlan()).thenReturn(plan);
            lenient().when(plan.getCouponBundleCount()).thenReturn(3);
            lenient().when(plan.getCouponDiscountPercentage()).thenReturn(new BigDecimal("10.00"));
            lenient().when(plan.getCouponValidityDays()).thenReturn(30);

            SubscriptionEntity subNoBundle = mock(SubscriptionEntity.class);
            SubscriptionPlanEntity planNoBundle = mock(SubscriptionPlanEntity.class);
            lenient().when(subNoBundle.getPlan()).thenReturn(planNoBundle);
            lenient().when(planNoBundle.getCouponBundleCount()).thenReturn(0);
            lenient().when(planNoBundle.getCouponDiscountPercentage()).thenReturn(BigDecimal.ZERO);
            lenient().when(planNoBundle.getCouponValidityDays()).thenReturn(30);

            return Stream.of(
                new GenerateCouponsScenario("T01: [CF] Gerar cupons para assinatura", sub, null, 3),
                new GenerateCouponsScenario("T02: [FE] Assinatura sem bundle de cupons", subNoBundle, null, 0));
        }
    }
}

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

    enum SecurityLevel {
        LOW, MEDIUM, HIGH
    }

    record ValidateCouponScenario(String description, String code, UUID subscriptionId, 
            UUID targetSubscriptionId, boolean couponExists, boolean isActive, 
            Integer maxUsageCount, Integer usageCount, LocalDateTime expiresAt,
            boolean isValidExpected, String expectedMessageContains, 
            SecurityLevel securityLevel) {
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
                SubscriptionCouponEntity coupon = mock(SubscriptionCouponEntity.class);
                when(coupon.getSubscriptionCouponId()).thenReturn(UUID.randomUUID());
                when(coupon.getCode()).thenReturn(scenario.code());
                when(coupon.getActive()).thenReturn(scenario.isActive());
                when(coupon.getMaxUsageCount()).thenReturn(scenario.maxUsageCount());
                when(coupon.getUsageCount()).thenReturn(scenario.usageCount());
                when(coupon.getExpiresAt()).thenReturn(scenario.expiresAt());
                
                boolean isValid = scenario.isActive() && (scenario.maxUsageCount() == null 
                        || scenario.usageCount() == null 
                        || scenario.usageCount() < scenario.maxUsageCount())
                        && (scenario.expiresAt() == null || scenario.expiresAt().isAfter(LocalDateTime.now()));
                when(coupon.isValid()).thenReturn(isValid);
                
                if (isValid) {
                    when(coupon.getDiscountPercentage()).thenReturn(new BigDecimal("10.00"));
                    when(coupon.getDiscountFixed()).thenReturn(null);
                }
                
                when(couponRepository.findByCodeAndSubscriptionId(scenario.code(), subscriptionId))
                        .thenReturn(Optional.of(coupon));
            } else {
                when(couponRepository.findByCodeAndSubscriptionId(anyString(), any(UUID.class)))
                        .thenReturn(Optional.empty());
            }

            SubscriptionCouponService.CouponValidationResult result = service.validateCoupon(
                    scenario.code(), scenario.targetSubscriptionId() != null ? subscriptionId : scenario.subscriptionId());

            assertNotNull(result);
            
            if (scenario.isValidExpected()) {
                assertTrue(result.valid(), "Expected valid coupon but got: " + result.message());
            } else {
                assertFalse(result.valid(), "Expected invalid coupon");
                if (scenario.expectedMessageContains() != null) {
                    assertTrue(result.message().contains(scenario.expectedMessageContains()),
                            "Message should contain: " + scenario.expectedMessageContains());
                }
            }
        }

        static Stream<ValidateCouponScenario> provideValidateCouponScenarios() {
            UUID sub1 = UUID.randomUUID();
            UUID sub2 = UUID.randomUUID();
            LocalDateTime now = LocalDateTime.now();
            LocalDateTime expiredDate = now.minusDays(1);
            LocalDateTime futureDate = now.plusDays(30);

            return Stream.of(
                new ValidateCouponScenario("T01: [CF] Validar cupom válido", "AFDA-ABCD1234", sub1, sub1,
                    true, true, 5, 0, futureDate, true, null, SecurityLevel.LOW),
                new ValidateCouponScenario("T02: [CF] Validar cupom no limite de uso (1 restante)", "AFDA-ABCD1235", sub1, sub1,
                    true, true, 1, 0, futureDate, true, null, SecurityLevel.LOW),
                new ValidateCouponScenario("T03: [FE] Cupom expirado", "AFDA-ABCD1236", sub1, sub1,
                    true, true, 5, 0, expiredDate, false, "expirado", SecurityLevel.LOW),
                new ValidateCouponScenario("T04: [FE] Cupom com uso máximo atingido", "AFDA-ABCD1237", sub1, sub1,
                    true, true, 2, 2, futureDate, false, "utilizado", SecurityLevel.LOW),
                new ValidateCouponScenario("T05: [FE] Cupom inativo", "AFDA-ABCD1238", sub1, sub1,
                    true, false, 5, 0, futureDate, false, "inativo", SecurityLevel.LOW),
                new ValidateCouponScenario("T06: [FE] Cupom inexistente", "AFDA-UNKNOWN", sub1, sub1,
                    false, true, 5, 0, futureDate, false, "não encontrado", SecurityLevel.LOW),
                new ValidateCouponScenario("T07: [BC] Cupom com uso máximo 1 já usado", "AFDA-ABCD1239", sub1, sub1,
                    true, true, 1, 1, futureDate, false, "utilizado", SecurityLevel.LOW),
                new ValidateCouponScenario("T08: [SA] Cupom de outra assinatura (access denied)", "AFDA-ABCD1240", sub1, sub2,
                    false, true, 5, 0, futureDate, false, "não encontrado", SecurityLevel.HIGH),
                new ValidateCouponScenario("T09: [SI] SQL Injection no código do cupom", "' OR '1'='1", sub1, sub1,
                    false, true, 5, 0, futureDate, false, "não encontrado", SecurityLevel.HIGH),
                new ValidateCouponScenario("T10: [SI] XSS no código do cupom", "<script>alert('xss')</script>", sub1, sub1,
                    false, true, 5, 0, futureDate, false, "não encontrado", SecurityLevel.HIGH));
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
                SubscriptionCouponEntity coupon = mock(SubscriptionCouponEntity.class);
                when(coupon.isValid()).thenReturn(scenario.isValid());
                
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

            if (scenario.expectedResult() != null) {
                assertFalse(result);
            } else {
                if (scenario.couponExists() && scenario.isValid()) {
                    assertTrue(result);
                    verify(couponRepository).save(any());
                } else {
                    assertFalse(result);
                }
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
                new UseCouponScenario("T04: [SA] Usar cupom de outra assinatura", "AFDA-ABCD1236", sub1, sub2,
                    true, true, null));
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
                SubscriptionCouponEntity coupon = mock(SubscriptionCouponEntity.class);
                when(coupon.getSubscriptionCouponId()).thenReturn(UUID.randomUUID());
                when(coupon.getCode()).thenReturn("AFDA-ABCD1234");
                when(coupon.getActive()).thenReturn(true);
                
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
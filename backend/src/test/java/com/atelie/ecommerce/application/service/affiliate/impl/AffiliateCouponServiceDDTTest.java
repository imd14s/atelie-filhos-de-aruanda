package com.atelie.ecommerce.application.service.affiliate.impl;

import com.atelie.ecommerce.application.service.affiliate.AffiliateCouponService;
import com.atelie.ecommerce.domain.affiliate.model.Affiliate;
import com.atelie.ecommerce.domain.affiliate.model.AffiliateCoupon;
import com.atelie.ecommerce.domain.affiliate.model.AffiliateStatus;
import com.atelie.ecommerce.domain.affiliate.repository.AffiliateCouponRepository;
import com.atelie.ecommerce.domain.affiliate.repository.AffiliateRepository;
import com.atelie.ecommerce.application.service.marketing.CouponService;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * DDT Tests for AffiliateCouponService.
 * Focuses on business rules for coupon generation and management.
 */
class AffiliateCouponServiceDDTTest {

    @Mock
    private AffiliateCouponRepository affiliateCouponRepository;

    @Mock
    private AffiliateRepository affiliateRepository;

    @Mock
    private CouponService couponService;

    @InjectMocks
    private AffiliateCouponServiceImpl affiliateCouponService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Nested
    @DisplayName("Geração de Cupom para Affiliate")
    class GenerateCoupon {

        @ParameterizedTest
        @MethodSource("provideValidGenerationScenarios")
        @DisplayName("[CF] {0}")
        void generateValidCoupon(GenerationScenario scenario) {
            // Arrange
            Affiliate affiliate = Affiliate.builder()
                    .id(scenario.affiliateId)
                    .status(scenario.affiliateStatus)
                    .code(scenario.affiliateCode)
                    .build();

            when(affiliateRepository.findById(scenario.affiliateId)).thenReturn(Optional.of(affiliate));
            when(affiliateCouponRepository.findByAffiliateId(scenario.affiliateId)).thenReturn(Optional.empty());
            
            com.atelie.ecommerce.domain.marketing.model.Coupon marketingCoupon = com.atelie.ecommerce.domain.marketing.model.Coupon.builder()
                    .id(UUID.randomUUID())
                    .code(scenario.affiliateCode)
                    .build();
            when(couponService.create(any(com.atelie.ecommerce.domain.marketing.model.Coupon.class))).thenReturn(marketingCoupon);

            AffiliateCoupon expectedCoupon = AffiliateCoupon.builder()
                    .affiliateId(scenario.affiliateId)
                    .discountPercentage(scenario.discount)
                    .build();
            
            when(affiliateCouponRepository.save(any(AffiliateCoupon.class))).thenReturn(expectedCoupon);

            // Act
            AffiliateCoupon result = affiliateCouponService.generateCouponForAffiliate(scenario.affiliateId, scenario.discount);

            // Assert
            assertNotNull(result);
            assertEquals(scenario.affiliateId, result.getAffiliateId());
            assertEquals(scenario.discount, result.getDiscountPercentage());
            
            verify(affiliateRepository).findById(scenario.affiliateId);
            verify(affiliateCouponRepository).save(any(AffiliateCoupon.class));
            // Deve chamar CouponService do Marketing para criar o cupom real
            verify(couponService, times(1)).create(any(com.atelie.ecommerce.domain.marketing.model.Coupon.class));
        }

        static Stream<GenerationScenario> provideValidGenerationScenarios() {
            UUID id1 = UUID.randomUUID();
            return Stream.of(
                new GenerationScenario("T01: Geração simples 5% para aprovado", id1, AffiliateStatus.APPROVED, "JOAO123", new BigDecimal("5.00")),
                new GenerationScenario("T02: Geração com 2.5%", UUID.randomUUID(), AffiliateStatus.APPROVED, "MARIA456", new BigDecimal("2.50")),
                new GenerationScenario("T03: Geração com 0% de desconto", UUID.randomUUID(), AffiliateStatus.APPROVED, "ZERO789", BigDecimal.ZERO)
            );
        }

        @ParameterizedTest
        @MethodSource("provideInvalidGenerationScenarios")
        @DisplayName("[FE/SI] {0}")
        void generateInvalidCoupon(InvalidScenario scenario) {
            // Arrange
            if (scenario.exists) {
                Affiliate affiliate = Affiliate.builder()
                        .id(scenario.affiliateId)
                        .status(scenario.affiliateStatus)
                        .build();
                when(affiliateRepository.findById(scenario.affiliateId)).thenReturn(Optional.of(affiliate));
            } else {
                when(affiliateRepository.findById(scenario.affiliateId)).thenReturn(Optional.empty());
            }

            // Act & Assert
            assertThrows(scenario.expectedException, () -> {
                affiliateCouponService.generateCouponForAffiliate(scenario.affiliateId, scenario.discount);
            });
        }

        static Stream<InvalidScenario> provideInvalidGenerationScenarios() {
            return Stream.of(
                new InvalidScenario("T04: Falha - Affiliate não encontrado", UUID.randomUUID(), false, null, new BigDecimal("5.00"), NotFoundException.class),
                new InvalidScenario("T05: Falha - Affiliate PENDING", UUID.randomUUID(), true, AffiliateStatus.PENDING, new BigDecimal("5.00"), IllegalStateException.class),
                new InvalidScenario("T06: Falha - Desconto > 5%", UUID.randomUUID(), true, AffiliateStatus.APPROVED, new BigDecimal("5.01"), IllegalArgumentException.class),
                new InvalidScenario("T07: Falha - Desconto negativo", UUID.randomUUID(), true, AffiliateStatus.APPROVED, new BigDecimal("-1.00"), IllegalArgumentException.class)
            );
        }
    }

    record GenerationScenario(String description, UUID affiliateId, AffiliateStatus affiliateStatus, String affiliateCode, BigDecimal discount) {}
    record InvalidScenario(String description, UUID affiliateId, boolean exists, AffiliateStatus affiliateStatus, BigDecimal discount, Class<? extends Throwable> expectedException) {}
}

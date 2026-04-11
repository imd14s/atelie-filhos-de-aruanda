package com.atelie.ecommerce.application.service.creator.impl;

import com.atelie.ecommerce.application.service.creator.CreatorCouponService;
import com.atelie.ecommerce.domain.creator.model.Creator;
import com.atelie.ecommerce.domain.creator.model.CreatorCoupon;
import com.atelie.ecommerce.domain.creator.model.CreatorStatus;
import com.atelie.ecommerce.domain.creator.repository.CreatorCouponRepository;
import com.atelie.ecommerce.domain.creator.repository.CreatorRepository;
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
 * DDT Tests for CreatorCouponService.
 * Focuses on business rules for coupon generation and management.
 */
class CreatorCouponServiceDDTTest {

    @Mock
    private CreatorCouponRepository creatorCouponRepository;

    @Mock
    private CreatorRepository creatorRepository;

    @Mock
    private CouponService couponService;

    @InjectMocks
    private CreatorCouponServiceImpl creatorCouponService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Nested
    @DisplayName("Geração de Cupom para Creator")
    class GenerateCoupon {

        @ParameterizedTest
        @MethodSource("provideValidGenerationScenarios")
        @DisplayName("[CF] {0}")
        void generateValidCoupon(GenerationScenario scenario) {
            // Arrange
            Creator creator = Creator.builder()
                    .id(scenario.creatorId)
                    .status(scenario.creatorStatus)
                    .code(scenario.creatorCode)
                    .build();

            when(creatorRepository.findById(scenario.creatorId)).thenReturn(Optional.of(creator));
            when(creatorCouponRepository.findByCreatorId(scenario.creatorId)).thenReturn(Optional.empty());
            
            com.atelie.ecommerce.domain.marketing.model.Coupon marketingCoupon = com.atelie.ecommerce.domain.marketing.model.Coupon.builder()
                    .id(UUID.randomUUID())
                    .code(scenario.creatorCode)
                    .build();
            when(couponService.create(any(com.atelie.ecommerce.domain.marketing.model.Coupon.class))).thenReturn(marketingCoupon);

            CreatorCoupon expectedCoupon = CreatorCoupon.builder()
                    .creatorId(scenario.creatorId)
                    .discountPercentage(scenario.discount)
                    .build();
            
            when(creatorCouponRepository.save(any(CreatorCoupon.class))).thenReturn(expectedCoupon);

            // Act
            CreatorCoupon result = creatorCouponService.generateCouponForCreator(scenario.creatorId, scenario.discount);

            // Assert
            assertNotNull(result);
            assertEquals(scenario.creatorId, result.getCreatorId());
            assertEquals(scenario.discount, result.getDiscountPercentage());
            
            verify(creatorRepository).findById(scenario.creatorId);
            verify(creatorCouponRepository).save(any(CreatorCoupon.class));
            // Deve chamar CouponService do Marketing para criar o cupom real
            verify(couponService, times(1)).create(any(com.atelie.ecommerce.domain.marketing.model.Coupon.class));
        }

        static Stream<GenerationScenario> provideValidGenerationScenarios() {
            UUID id1 = UUID.randomUUID();
            return Stream.of(
                new GenerationScenario("T01: Geração simples 5% para aprovado", id1, CreatorStatus.APPROVED, "JOAO123", new BigDecimal("5.00")),
                new GenerationScenario("T02: Geração com 2.5%", UUID.randomUUID(), CreatorStatus.APPROVED, "MARIA456", new BigDecimal("2.50")),
                new GenerationScenario("T03: Geração com 0% de desconto", UUID.randomUUID(), CreatorStatus.APPROVED, "ZERO789", BigDecimal.ZERO)
            );
        }

        @ParameterizedTest
        @MethodSource("provideInvalidGenerationScenarios")
        @DisplayName("[FE/SI] {0}")
        void generateInvalidCoupon(InvalidScenario scenario) {
            // Arrange
            if (scenario.exists) {
                Creator creator = Creator.builder()
                        .id(scenario.creatorId)
                        .status(scenario.creatorStatus)
                        .build();
                when(creatorRepository.findById(scenario.creatorId)).thenReturn(Optional.of(creator));
            } else {
                when(creatorRepository.findById(scenario.creatorId)).thenReturn(Optional.empty());
            }

            // Act & Assert
            assertThrows(scenario.expectedException, () -> {
                creatorCouponService.generateCouponForCreator(scenario.creatorId, scenario.discount);
            });
        }

        static Stream<InvalidScenario> provideInvalidGenerationScenarios() {
            return Stream.of(
                new InvalidScenario("T04: Falha - Creator não encontrado", UUID.randomUUID(), false, null, new BigDecimal("5.00"), NotFoundException.class),
                new InvalidScenario("T05: Falha - Creator PENDING", UUID.randomUUID(), true, CreatorStatus.PENDING, new BigDecimal("5.00"), IllegalStateException.class),
                new InvalidScenario("T06: Falha - Desconto > 5%", UUID.randomUUID(), true, CreatorStatus.APPROVED, new BigDecimal("5.01"), IllegalArgumentException.class),
                new InvalidScenario("T07: Falha - Desconto negativo", UUID.randomUUID(), true, CreatorStatus.APPROVED, new BigDecimal("-1.00"), IllegalArgumentException.class)
            );
        }
    }

    record GenerationScenario(String description, UUID creatorId, CreatorStatus creatorStatus, String creatorCode, BigDecimal discount) {}
    record InvalidScenario(String description, UUID creatorId, boolean exists, CreatorStatus creatorStatus, BigDecimal discount, Class<? extends Throwable> expectedException) {}
}

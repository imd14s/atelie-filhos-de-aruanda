package com.atelie.ecommerce.application.service.affiliate.impl;

import com.atelie.ecommerce.domain.affiliate.model.CommissionStatus;
import com.atelie.ecommerce.domain.affiliate.model.AffiliateCommission;
import com.atelie.ecommerce.domain.affiliate.repository.AffiliateCommissionRepository;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * DDT Tests for AffiliateCommissionService.
 */
class AffiliateCommissionServiceDDTTest {

    @Mock
    private AffiliateCommissionRepository commissionRepository;

    @InjectMocks
    private AffiliateCommissionServiceImpl commissionService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Nested
    @DisplayName("Cálculo e Registro de Comissão")
    class CalculateAndRecord {

        @ParameterizedTest
        @MethodSource("provideCalculationScenarios")
        @DisplayName("[CF] {0}")
        void calculateCommission(CalculationScenario scenario) {
            // Act
            AffiliateCommission result = commissionService.calculateCommission(
                scenario.affiliateId, scenario.orderId, scenario.subtotal, scenario.rate
            );

            // Assert
            assertNotNull(result);
            assertEquals(scenario.expectedValue, result.getValue());
            assertEquals(scenario.affiliateId, result.getAffiliateId());
            assertEquals(scenario.orderId, result.getOrderId());
        }

        static Stream<CalculationScenario> provideCalculationScenarios() {
            UUID cId = UUID.randomUUID();
            UUID oId = UUID.randomUUID();
            return Stream.of(
                new CalculationScenario("T01: 10% de 100.00 = 10.00", cId, oId, new BigDecimal("100.00"), new BigDecimal("10.00"), new BigDecimal("10.00")),
                new CalculationScenario("T02: 5% de 50.00 = 2.50", cId, oId, new BigDecimal("50.00"), new BigDecimal("5.00"), new BigDecimal("2.50")),
                new CalculationScenario("T03: 15% de 150.00 = 22.50", cId, oId, new BigDecimal("150.00"), new BigDecimal("15.00"), new BigDecimal("22.50")),
                new CalculationScenario("T04: 0% comissão", cId, oId, new BigDecimal("100.00"), BigDecimal.ZERO, new BigDecimal("0.00"))
            );
        }

        @Test
        @DisplayName("[CF] T05: Registro de comissão com status PENDING")
        void recordCommission() {
            // Arrange
            UUID affiliateId = UUID.randomUUID();
            UUID orderId = UUID.randomUUID();
            BigDecimal value = new BigDecimal("10.00");

            when(commissionRepository.save(any(AffiliateCommission.class))).thenAnswer(i -> i.getArguments()[0]);

            // Act
            AffiliateCommission result = commissionService.recordCommission(affiliateId, orderId, value);

            // Assert
            assertNotNull(result);
            assertEquals(CommissionStatus.PENDING, result.getStatus());
            assertEquals(value, result.getValue());
            assertNotNull(result.getAvailableAt());
            assertTrue(result.getAvailableAt().isAfter(LocalDateTime.now().plusDays(6)));
            
            verify(commissionRepository).save(any(AffiliateCommission.class));
        }
    }

    @Nested
    @DisplayName("Liberação de Comissões")
    class ReleaseCommissions {

        @Test
        @DisplayName("[CF] T06: Liberação de comissões que passaram do prazo")
        void releaseCommissions() {
            // Arrange
            UUID affiliateId = UUID.randomUUID();
            AffiliateCommission pending1 = AffiliateCommission.builder()
                .id(UUID.randomUUID())
                .status(CommissionStatus.PENDING)
                .availableAt(LocalDateTime.now().minusDays(1))
                .build();
            
            AffiliateCommission pending2 = AffiliateCommission.builder()
                .id(UUID.randomUUID())
                .status(CommissionStatus.PENDING)
                .availableAt(LocalDateTime.now().plusDays(1))
                .build();

            when(commissionRepository.findByAffiliateIdAndStatus(affiliateId, CommissionStatus.PENDING))
                .thenReturn(List.of(pending1, pending2));

            // Act
            commissionService.releaseCommissions(affiliateId);

            // Assert
            assertEquals(CommissionStatus.AVAILABLE, pending1.getStatus());
            assertEquals(CommissionStatus.PENDING, pending2.getStatus()); // Ainda no prazo
            
            verify(commissionRepository, times(1)).save(pending1);
            verify(commissionRepository, never()).save(pending2);
        }
    }

    record CalculationScenario(String description, UUID affiliateId, UUID orderId, BigDecimal subtotal, BigDecimal rate, BigDecimal expectedValue) {}
}

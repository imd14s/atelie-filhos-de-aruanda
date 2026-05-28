package com.atelie.ecommerce.application.service.affiliate.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import com.atelie.ecommerce.domain.affiliate.model.AffiliateCommission;
import com.atelie.ecommerce.domain.affiliate.model.CommissionStatus;
import com.atelie.ecommerce.domain.affiliate.repository.AffiliateCommissionRepository;
import com.atelie.ecommerce.domain.exception.NotFoundException;

/** DDT Tests for AffiliateCommissionService. */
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
		void calculateCommission(String description, UUID affiliateId, UUID orderId, BigDecimal subtotal, BigDecimal rate, BigDecimal expectedValue) {
			// Act
			AffiliateCommission result = commissionService.calculateCommission(affiliateId, orderId, subtotal, rate);

			// Assert
			assertNotNull(result);
			assertEquals(expectedValue, result.getValue(), "Erro no cálculo da comissão: " + description);
			assertEquals(affiliateId, result.getAffiliateId());
			assertEquals(orderId, result.getOrderId());
		}

		static Stream<Arguments> provideCalculationScenarios() {
			UUID cId = UUID.randomUUID();
			UUID oId = UUID.randomUUID();
			return Stream.of(
					Arguments.of("T01: 10% de 100.00 = 10.00", cId, oId, new BigDecimal("100.00"), new BigDecimal("10.00"), new BigDecimal("10.00")),
					Arguments.of("T02: 5% de 50.00 = 2.50", cId, oId, new BigDecimal("50.00"), new BigDecimal("5.00"), new BigDecimal("2.50")),
					Arguments.of("T03: 15% de 150.00 = 22.50", cId, oId, new BigDecimal("150.00"), new BigDecimal("15.00"), new BigDecimal("22.50")),
					Arguments.of("T04: 0% comissão", cId, oId, new BigDecimal("100.00"), BigDecimal.ZERO, new BigDecimal("0.00")),
					Arguments.of("T05: Faixa de valor - Alto valor (10% de 1000.00)", cId, oId, new BigDecimal("1000.00"), new BigDecimal("10.00"), new BigDecimal("100.00")),
					Arguments.of("T06: Faixa de valor - Baixo valor (5% de 10.00)", cId, oId, new BigDecimal("10.00"), new BigDecimal("5.00"), new BigDecimal("0.50"))
			);
		}

		@Test
		@DisplayName("[CF] T07: Registro de comissão com status PENDING")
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
		@DisplayName("[CF] T08: Liberação de comissões que passaram do prazo")
		void releaseCommissions() {
			// Arrange
			UUID affiliateId = UUID.randomUUID();
			AffiliateCommission pending1 = AffiliateCommission.builder().id(UUID.randomUUID())
					.status(CommissionStatus.PENDING).availableAt(LocalDateTime.now().minusDays(1)).build();

			AffiliateCommission pending2 = AffiliateCommission.builder().id(UUID.randomUUID())
					.status(CommissionStatus.PENDING).availableAt(LocalDateTime.now().plusDays(1)).build();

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

    @Nested
    @DisplayName("Cancelamento de Comissões")
    class CancelCommissions {

        @Test
        @DisplayName("[CF] T09: Cancelamento de comissão PENDING deve ter sucesso")
        void cancelCommission_WhenPending_ShouldSucceed() {
            // Arrange
            UUID commissionId = UUID.randomUUID();
            AffiliateCommission commission = AffiliateCommission.builder()
                .id(commissionId)
                .status(CommissionStatus.PENDING)
                .build();

            when(commissionRepository.findById(commissionId)).thenReturn(Optional.of(commission));
            when(commissionRepository.save(any(AffiliateCommission.class))).thenReturn(commission);

            // Act
            commissionService.cancelCommission(commissionId, "Order cancelled");

            // Assert
            assertEquals(CommissionStatus.CANCELLED, commission.getStatus());
            assertEquals("Order cancelled", commission.getCancellationReason());
            assertNotNull(commission.getCancelledAt());
            verify(commissionRepository).save(commission);
        }

        @Test
        @DisplayName("[FE] T10: Cancelamento de comissão já paga deve falhar")
        void cancelCommission_WhenPaid_ShouldThrowException() {
            // Arrange
            UUID commissionId = UUID.randomUUID();
            AffiliateCommission commission = AffiliateCommission.builder()
                .id(commissionId)
                .status(CommissionStatus.PAID)
                .build();

            when(commissionRepository.findById(commissionId)).thenReturn(Optional.of(commission));

            // Act & Assert
            assertThrows(IllegalStateException.class, () -> commissionService.cancelCommission(commissionId, "Reason"));
            verify(commissionRepository, never()).save(any());
        }

        @Test
        @DisplayName("[FE] T11: Cancelamento de comissão inexistente deve lançar NotFoundException")
        void cancelCommission_WhenNotFound_ShouldThrowException() {
            // Arrange
            UUID commissionId = UUID.randomUUID();
            when(commissionRepository.findById(commissionId)).thenReturn(Optional.empty());

            // Act & Assert
            assertThrows(NotFoundException.class, () -> commissionService.cancelCommission(commissionId, "Reason"));
        }
    }

    @Nested
    @DisplayName("Pagamento de Comissões")
    class PayCommission {

        @Test
        @DisplayName("[CF] T12: Pagamento de comissão AVAILABLE deve ter sucesso")
        void payCommission_WhenAvailable_ShouldSucceed() {
            // Arrange
            UUID commissionId = UUID.randomUUID();
            AffiliateCommission commission = AffiliateCommission.builder()
                .id(commissionId)
                .affiliateId(UUID.randomUUID())
                .status(CommissionStatus.AVAILABLE)
                .availableAt(LocalDateTime.now().minusDays(1))
                .value(new BigDecimal("15.00"))
                .build();

            when(commissionRepository.findById(commissionId)).thenReturn(Optional.of(commission));
            when(commissionRepository.save(any(AffiliateCommission.class))).thenReturn(commission);

            // Act
            AffiliateCommission result = commissionService.payCommission(commissionId);

            // Assert
            assertEquals(CommissionStatus.PAID, result.getStatus());
            assertNotNull(result.getPaidAt());
            verify(commissionRepository).save(commission);
        }

        @Test
        @DisplayName("[FE] T13: Pagamento de comissão PENDING deve falhar")
        void payCommission_WhenPending_ShouldThrowException() {
            // Arrange
            UUID commissionId = UUID.randomUUID();
            AffiliateCommission commission = AffiliateCommission.builder()
                .id(commissionId)
                .status(CommissionStatus.PENDING)
                .build();

            when(commissionRepository.findById(commissionId)).thenReturn(Optional.of(commission));

            // Act & Assert
            assertThrows(IllegalStateException.class, () -> commissionService.payCommission(commissionId));
            verify(commissionRepository, never()).save(any());
        }

        @Test
        @DisplayName("[FE] T14: Pagamento de comissão já PAID deve falhar")
        void payCommission_WhenAlreadyPaid_ShouldThrowException() {
            // Arrange
            UUID commissionId = UUID.randomUUID();
            AffiliateCommission commission = AffiliateCommission.builder()
                .id(commissionId)
                .status(CommissionStatus.PAID)
                .paidAt(LocalDateTime.now().minusDays(1))
                .build();

            when(commissionRepository.findById(commissionId)).thenReturn(Optional.of(commission));

            // Act & Assert
            assertThrows(IllegalStateException.class, () -> commissionService.payCommission(commissionId));
            verify(commissionRepository, never()).save(any());
        }

        @Test
        @DisplayName("[FE] T15: Pagamento de comissão inexistente deve lançar NotFoundException")
        void payCommission_WhenNotFound_ShouldThrowException() {
            // Arrange
            UUID commissionId = UUID.randomUUID();
            when(commissionRepository.findById(commissionId)).thenReturn(Optional.empty());

            // Act & Assert
            assertThrows(NotFoundException.class, () -> commissionService.payCommission(commissionId));
        }
    }
}

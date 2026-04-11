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
 * DDT Tests for AffiliateCommission domain model.
 * 
 * <p>Tests cover:</p>
 * <ul>
 *   <li>Happy path scenarios (CF - Caminho Feliz)</li>
 *   <li>Boundary cases (BC - Boundary Cases)</li>
 *   <li>Security tests (SI - Security/Injection)</li>
 *   <li>Error cases (FE - Falhas de Erro)</li>
 * </ul>
 */
class AffiliateCommissionDDTTest {

    @Nested
    @DisplayName("Criacao de AffiliateCommission")
    class CreateAffiliateCommission {

        @ParameterizedTest
        @MethodSource("provideValidScenarios")
        @DisplayName("[CF] {0}")
        void createValidAffiliateCommission(CommissionScenario scenario) {
            AffiliateCommission commission = AffiliateCommission.builder()
                .id(scenario.id())
                .affiliateId(scenario.affiliateId())
                .orderId(scenario.orderId())
                .value(scenario.value())
                .status(scenario.status())
                .availableAt(scenario.availableAt())
                .createdAt(scenario.createdAt())
                .build();

            assertEquals(scenario.id(), commission.getId());
            assertEquals(scenario.affiliateId(), commission.getAffiliateId());
            assertEquals(scenario.orderId(), commission.getOrderId());
            assertEquals(scenario.value(), commission.getValue());
            assertEquals(scenario.status(), commission.getStatus());
        }

        static Stream<CommissionScenario> provideValidScenarios() {
            LocalDateTime now = LocalDateTime.now();
            LocalDateTime availableAt = now.plusDays(7);

            return Stream.of(
                new CommissionScenario("T01: Comissao PENDING",
                    UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                    new BigDecimal("15.50"), CommissionStatus.PENDING, availableAt, now),

                new CommissionScenario("T02: Comissao AVAILABLE",
                    UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                    new BigDecimal("25.00"), CommissionStatus.AVAILABLE, availableAt, now),

                new CommissionScenario("T03: Comissao PAID",
                    UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                    new BigDecimal("10.00"), CommissionStatus.PAID, availableAt, now),

                new CommissionScenario("T04: Comissao CANCELLED",
                    UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                    new BigDecimal("0.00"), CommissionStatus.CANCELLED, null, now),

                new CommissionScenario("T05: Comissao com valor zero",
                    UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                    new BigDecimal("0.00"), CommissionStatus.PENDING, availableAt, now)
            );
        }

        record CommissionScenario(String description, UUID id, UUID affiliateId, UUID orderId,
                                 BigDecimal value, CommissionStatus status,
                                 LocalDateTime availableAt, LocalDateTime createdAt) {}
    }

    @Nested
    @DisplayName("Calculo de Comissao")
    class CommissionCalculation {

        @ParameterizedTest
        @MethodSource("provideCalculationScenarios")
        @DisplayName("[CF] {0}")
        void calculateCommission(CalculationScenario scenario) {
            BigDecimal result = AffiliateCommission.calculateCommission(
                scenario.orderSubtotal(),
                scenario.commissionRate()
            );

            assertEquals(scenario.expected(), result);
        }

        static Stream<CalculationScenario> provideCalculationScenarios() {
            return Stream.of(
                new CalculationScenario("T06: 10% de R$100.00", new BigDecimal("100.00"), new BigDecimal("10.00"), new BigDecimal("10.00")),
                new CalculationScenario("T07: 15% de R$200.00", new BigDecimal("200.00"), new BigDecimal("15.00"), new BigDecimal("30.00")),
                new CalculationScenario("T08: 5% de R$50.00", new BigDecimal("50.00"), new BigDecimal("5.00"), new BigDecimal("2.50")),
                new CalculationScenario("T09: Subtotal zero", new BigDecimal("0.00"), new BigDecimal("10.00"), new BigDecimal("0.00")),
                new CalculationScenario("T10: Taxa zero", new BigDecimal("100.00"), new BigDecimal("0.00"), new BigDecimal("0.00")),
                new CalculationScenario("T11: Subtotal nulo", null, new BigDecimal("10.00"), BigDecimal.ZERO),
                new CalculationScenario("T12: Taxa nula", new BigDecimal("100.00"), null, BigDecimal.ZERO),
                new CalculationScenario("T13: Ambos nulos", null, null, BigDecimal.ZERO)
            );
        }

        record CalculationScenario(String description, BigDecimal orderSubtotal, BigDecimal commissionRate, BigDecimal expected) {}

        @ParameterizedTest
        @MethodSource("provideValueValidationScenarios")
        @DisplayName("[CF/BC] {0}")
        void validateValue(ValueValidationScenario scenario) {
            boolean result = AffiliateCommission.isValidValue(scenario.value());
            assertEquals(scenario.valid(), result);
        }

        static Stream<ValueValidationScenario> provideValueValidationScenarios() {
            return Stream.of(
                new ValueValidationScenario("T14: Valor zero valido", new BigDecimal("0.00"), true),
                new ValueValidationScenario("T15: Valor positivo valido", new BigDecimal("100.00"), true),
                new ValueValidationScenario("T16: Valor negativo invalido", new BigDecimal("-1.00"), false),
                new ValueValidationScenario("T17: Valor nulo invalido", null, false)
            );
        }

        record ValueValidationScenario(String description, BigDecimal value, boolean valid) {}
    }

    @Nested
    @DisplayName("Calculo de Disponibilidade")
    class AvailabilityCalculation {

        @Test
        @DisplayName("[CF] T18: calculateAvailableAt soma 7 dias")
        void calculateAvailableAtAdds7Days() {
            LocalDateTime createdAt = LocalDateTime.of(2024, 1, 1, 10, 0);
            LocalDateTime expected = LocalDateTime.of(2024, 1, 8, 10, 0);

            assertEquals(expected, AffiliateCommission.calculateAvailableAt(createdAt));
        }

        @Test
        @DisplayName("[BC] T19: calculateAvailableAt com null retorna null")
        void calculateAvailableAtWithNullReturnsNull() {
            assertNull(AffiliateCommission.calculateAvailableAt(null));
        }

        @Test
        @DisplayName("[CF] T20: WAITING_PERIOD_DAYS e 7")
        void waitingPeriodIs7Days() {
            assertEquals(7, AffiliateCommission.WAITING_PERIOD_DAYS);
        }
    }

    @Nested
    @DisplayName("Verificacao de Status")
    class StatusChecks {

        @ParameterizedTest
        @MethodSource("provideStatusScenarios")
        @DisplayName("[CF] {0}")
        void checkStatus(StatusScenario scenario) {
            AffiliateCommission commission = AffiliateCommission.builder()
                .status(scenario.status())
                .createdAt(LocalDateTime.now().minusDays(8))
                .availableAt(LocalDateTime.now().minusDays(1))
                .build();

            assertEquals(scenario.availableForPayment(), commission.isAvailableForPayment());
            assertEquals(scenario.canBeReleased(), commission.canBeReleased());
            assertEquals(scenario.canBeCancelled(), commission.canBeCancelled());
        }

        static Stream<StatusScenario> provideStatusScenarios() {
            return Stream.of(
                new StatusScenario("T21: PENDING status", CommissionStatus.PENDING, false, true, true),
                new StatusScenario("T22: AVAILABLE status", CommissionStatus.AVAILABLE, true, false, true),
                new StatusScenario("T23: PAID status", CommissionStatus.PAID, false, false, false),
                new StatusScenario("T24: CANCELLED status", CommissionStatus.CANCELLED, false, false, false)
            );
        }

        record StatusScenario(String description, CommissionStatus status,
                             boolean availableForPayment, boolean canBeReleased, boolean canBeCancelled) {}

        @Test
        @DisplayName("[BC] T25: PENDING nao disponivel se dentro do periodo de espera")
        void pendingNotAvailableWithinWaitingPeriod() {
            AffiliateCommission commission = AffiliateCommission.builder()
                .status(CommissionStatus.PENDING)
                .createdAt(LocalDateTime.now())
                .build();

            assertFalse(commission.isAvailableForPayment());
        }
    }

    @Nested
    @DisplayName("Seguranca - XSS e Injection")
    class SecurityValidation {

        @Test
        @DisplayName("[SI] T26: Nao ha campos de texto para XSS no AffiliateCommission")
        void noXssFieldsInAffiliateCommission() {
            AffiliateCommission commission = AffiliateCommission.builder()
                .id(UUID.randomUUID())
                .affiliateId(UUID.randomUUID())
                .orderId(UUID.randomUUID())
                .value(new BigDecimal("15.00"))
                .status(CommissionStatus.PENDING)
                .build();

            assertNotNull(commission);
            assertEquals(new BigDecimal("15.00"), commission.getValue());
        }
    }

    @Nested
    @DisplayName("Edge Cases e Boundary Cases")
    class EdgeCases {

        @ParameterizedTest
        @MethodSource("provideBoundaryScenarios")
        @DisplayName("[BC] {0}")
        void boundaryTests(BoundaryScenario scenario) {
            AffiliateCommission commission = AffiliateCommission.builder()
                .id(scenario.id())
                .affiliateId(scenario.affiliateId())
                .orderId(scenario.orderId())
                .value(scenario.value())
                .build();

            assertEquals(scenario.id(), commission.getId());
            assertEquals(scenario.value(), commission.getValue());
        }

        static Stream<BoundaryScenario> provideBoundaryScenarios() {
            return Stream.of(
                new BoundaryScenario("T27: Valor muito alto", UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                    new BigDecimal("999999.99")),
                new BoundaryScenario("T28: Valor com muitas casas decimais", UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                    new BigDecimal("10.123456")),
                new BoundaryScenario("T29: Valor centavo", UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                    new BigDecimal("0.01"))
            );
        }

        record BoundaryScenario(String description, UUID id, UUID affiliateId, UUID orderId, BigDecimal value) {}

        @Test
        @DisplayName("[BC] T30: Todos os campos nulos")
        void allFieldsNull() {
            AffiliateCommission commission = AffiliateCommission.builder().build();
            assertNull(commission.getId());
            assertNull(commission.getAffiliateId());
            assertNull(commission.getOrderId());
            assertNull(commission.getValue());
            assertNull(commission.getStatus());
        }
    }

    @Nested
    @DisplayName("Testes de Imutabilidade e Metodos Basicos")
    class BasicMethods {

        @Test
        @DisplayName("[CF] T31: Builder cria objetos independentes")
        void builderCreatesIndependentObjects() {
            AffiliateCommission commission1 = AffiliateCommission.builder()
                .value(new BigDecimal("10.00"))
                .build();

            AffiliateCommission commission2 = AffiliateCommission.builder()
                .value(new BigDecimal("20.00"))
                .build();

            assertNotEquals(commission1.getValue(), commission2.getValue());
        }

        @Test
        @DisplayName("[CF] T32: toString nao lanca excecao")
        void toStringWorks() {
            AffiliateCommission commission = AffiliateCommission.builder()
                .id(UUID.randomUUID())
                .value(new BigDecimal("15.00"))
                .status(CommissionStatus.PENDING)
                .build();

            assertNotNull(commission.toString());
        }

        @Test
        @DisplayName("[CF] T33: equals e hashCode funcionam")
        void equalsAndHashCode() {
            UUID id = UUID.randomUUID();
            UUID affiliateId = UUID.randomUUID();
            UUID orderId = UUID.randomUUID();

            AffiliateCommission commission1 = AffiliateCommission.builder()
                .id(id)
                .affiliateId(affiliateId)
                .orderId(orderId)
                .build();

            AffiliateCommission commission2 = AffiliateCommission.builder()
                .id(id)
                .affiliateId(affiliateId)
                .orderId(orderId)
                .build();

            assertEquals(commission1, commission2);
            assertEquals(commission1.hashCode(), commission2.hashCode());
        }
    }
}

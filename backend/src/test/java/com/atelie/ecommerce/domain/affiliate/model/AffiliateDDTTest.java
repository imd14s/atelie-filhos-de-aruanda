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
 * DDT Tests for Affiliate domain model.
 * 
 * <p>Tests cover:</p>
 * <ul>
 *   <li>Happy path scenarios (CF - Caminho Feliz)</li>
 *   <li>Boundary cases (BC - Boundary Cases)</li>
 *   <li>Security tests (SI - Security/Injection)</li>
 *   <li>Error cases (FE - Falhas de Erro)</li>
 * </ul>
 */
class AffiliateDDTTest {

    @Nested
    @DisplayName("Criação de Affiliate")
    class CreateAffiliate {

        @ParameterizedTest
        @MethodSource("provideValidScenarios")
        @DisplayName("[CF] {0}")
        void createValidAffiliate(AffiliateScenario scenario) {
            Affiliate affiliate = Affiliate.builder()
                .id(scenario.id())
                .userId(scenario.userId())
                .status(scenario.status())
                .code(scenario.code())
                .commissionRate(scenario.commissionRate())
                .appliedAt(scenario.appliedAt())
                .approvedAt(scenario.approvedAt())
                .createdAt(scenario.createdAt())
                .updatedAt(scenario.updatedAt())
                .build();

            assertEquals(scenario.id(), affiliate.getId());
            assertEquals(scenario.userId(), affiliate.getUserId());
            assertEquals(scenario.status(), affiliate.getStatus());
            assertEquals(scenario.code(), affiliate.getCode());
            assertEquals(scenario.commissionRate(), affiliate.getCommissionRate());
        }

        static Stream<AffiliateScenario> provideValidScenarios() {
            LocalDateTime now = LocalDateTime.now();
            return Stream.of(
                new AffiliateScenario("T01: Affiliate PENDING com taxa padrao",
                    UUID.randomUUID(), UUID.randomUUID(), AffiliateStatus.PENDING,
                    "AFFILIATE123", new BigDecimal("10.00"), now, null, now, now),

                new AffiliateScenario("T02: Affiliate APPROVED",
                    UUID.randomUUID(), UUID.randomUUID(), AffiliateStatus.APPROVED,
                    "CRABC1234", new BigDecimal("15.00"), now.minusDays(5), now, now, now),

                new AffiliateScenario("T03: Affiliate com taxa minima",
                    UUID.randomUUID(), UUID.randomUUID(), AffiliateStatus.APPROVED,
                    "CRMIN", new BigDecimal("0.00"), now, now, now, now),

                new AffiliateScenario("T04: Affiliate com taxa maxima",
                    UUID.randomUUID(), UUID.randomUUID(), AffiliateStatus.APPROVED,
                    "CRMAX", new BigDecimal("50.00"), now, now, now, now),

                new AffiliateScenario("T05: Affiliate REJECTED",
                    UUID.randomUUID(), UUID.randomUUID(), AffiliateStatus.REJECTED,
                    "CRREJ", new BigDecimal("10.00"), now, null, now, now),

                new AffiliateScenario("T06: Affiliate SUSPENDED",
                    UUID.randomUUID(), UUID.randomUUID(), AffiliateStatus.SUSPENDED,
                    "CRSUS", new BigDecimal("12.50"), now.minusDays(10), now.minusDays(5), now, now)
            );
        }

        record AffiliateScenario(String description, UUID id, UUID userId, AffiliateStatus status,
                              String code, BigDecimal commissionRate, LocalDateTime appliedAt,
                              LocalDateTime approvedAt, LocalDateTime createdAt, LocalDateTime updatedAt) {}
    }

    @Nested
    @DisplayName("Validacao de Taxa de Comissao")
    class CommissionRateValidation {

        @ParameterizedTest
        @MethodSource("provideCommissionRateScenarios")
        @DisplayName("[CF/BC] {0}")
        void validateCommissionRate(CommissionRateScenario scenario) {
            boolean result = Affiliate.isValidCommissionRate(scenario.rate());
            assertEquals(scenario.expected(), result);
        }

        static Stream<CommissionRateScenario> provideCommissionRateScenarios() {
            return Stream.of(
                new CommissionRateScenario("T07: Taxa zero (valida)", new BigDecimal("0.00"), true),
                new CommissionRateScenario("T08: Taxa 10% (valida)", new BigDecimal("10.00"), true),
                new CommissionRateScenario("T09: Taxa 50% (valida)", new BigDecimal("50.00"), true),
                new CommissionRateScenario("T10: Taxa 25.5% (valida)", new BigDecimal("25.50"), true),
                new CommissionRateScenario("T11: Taxa negativa (invalida)", new BigDecimal("-1.00"), false),
                new CommissionRateScenario("T12: Taxa 51% (invalida)", new BigDecimal("51.00"), false),
                new CommissionRateScenario("T13: Taxa 100% (invalida)", new BigDecimal("100.00"), false),
                new CommissionRateScenario("T14: Taxa nula (invalida)", null, false)
            );
        }

        record CommissionRateScenario(String description, BigDecimal rate, boolean expected) {}
    }

    @Nested
    @DisplayName("Verificacao de Status")
    class StatusChecks {

        @ParameterizedTest
        @MethodSource("provideStatusScenarios")
        @DisplayName("[CF] {0}")
        void checkStatus(StatusScenario scenario) {
            Affiliate affiliate = Affiliate.builder()
                .status(scenario.status())
                .build();

            assertEquals(scenario.isActive(), affiliate.isActive());
            assertEquals(scenario.canBeApproved(), affiliate.canBeApproved());
            assertEquals(scenario.canBeSuspended(), affiliate.canBeSuspended());
            assertEquals(scenario.canBeReinstated(), affiliate.canBeReinstated());
        }

        static Stream<StatusScenario> provideStatusScenarios() {
            return Stream.of(
                new StatusScenario("T15: PENDING status", AffiliateStatus.PENDING, false, true, false, false),
                new StatusScenario("T16: APPROVED status", AffiliateStatus.APPROVED, true, false, true, false),
                new StatusScenario("T17: REJECTED status", AffiliateStatus.REJECTED, false, false, false, false),
                new StatusScenario("T18: SUSPENDED status", AffiliateStatus.SUSPENDED, false, false, false, true)
            );
        }

        record StatusScenario(String description, AffiliateStatus status, boolean isActive,
                             boolean canBeApproved, boolean canBeSuspended, boolean canBeReinstated) {}
    }

    @Nested
    @DisplayName("Geracao de Codigo")
    class CodeGeneration {

        @ParameterizedTest
        @MethodSource("provideCodeGenerationScenarios")
        @DisplayName("[CF/BC] {0}")
        void generateCode(CodeScenario scenario) {
            String code = Affiliate.generateCode(scenario.baseName());

            assertNotNull(code);
            assertTrue(code.length() >= 6);
            assertTrue(code.matches("[A-Z0-9]+"));
            assertEquals(scenario.expectedMinLength(), Math.min(code.length(), 10));
        }

        static Stream<CodeScenario> provideCodeGenerationScenarios() {
            return Stream.of(
                new CodeScenario("T19: Nome valido", "Joao Silva", 10),
                new CodeScenario("T20: Nome com caracteres especiais", "Maria@#$%Silva", 10),
                new CodeScenario("T21: Nome vazio", "", 10),
                new CodeScenario("T22: Nome nulo", null, 10),
                new CodeScenario("T23: Nome muito longo", "EsteEhUmNomeMuitoLongoParaTeste", 10),
                new CodeScenario("T24: Nome com espacos", "Nome Com Espacos", 10)
            );
        }

        record CodeScenario(String description, String baseName, int expectedMinLength) {}

        @Test
        @DisplayName("[CF] T25: Codigo gerado e unico")
        void generatedCodeIsUnique() {
            String code1 = Affiliate.generateCode("Test");
            String code2 = Affiliate.generateCode("Test");

            assertNotEquals(code1, code2, "Generated codes should be unique");
        }
    }

    @Nested
    @DisplayName("Seguranca - XSS e Injection")
    class SecurityValidation {

        @ParameterizedTest
        @MethodSource("provideSecurityScenarios")
        @DisplayName("[SI] {0}")
        void securityTests(SecurityScenario scenario) {
            Affiliate affiliate = Affiliate.builder()
                .code(scenario.value())
                .rejectionReason(scenario.value())
                .suspensionReason(scenario.value())
                .build();

            assertEquals(scenario.value(), affiliate.getCode());
            assertEquals(scenario.value(), affiliate.getRejectionReason());
            assertEquals(scenario.value(), affiliate.getSuspensionReason());
        }

        static Stream<SecurityScenario> provideSecurityScenarios() {
            return Stream.of(
                new SecurityScenario("T26: XSS script tag no codigo", "<script>alert('xss')</script>"),
                new SecurityScenario("T27: XSS img onerror", "<img src=x onerror=alert(1)>"),
                new SecurityScenario("T28: SQL injection OR", "'; OR '1'='1"),
                new SecurityScenario("T29: HTML entities", "&lt;script&gt;alert(1)&lt;/script&gt;"),
                new SecurityScenario("T30: Path traversal", "../../../etc/passwd"),
                new SecurityScenario("T31: JavaScript protocol", "javascript:alert(1)"),
                new SecurityScenario("T32: Unicode escape", "\\u003Cscript\\u003E"),
                new SecurityScenario("T33: Null byte injection", "test" + (char)0 + "code")
            );
        }

        record SecurityScenario(String description, String value) {}
    }

    @Nested
    @DisplayName("Edge Cases e Boundary Cases")
    class EdgeCases {

        @ParameterizedTest
        @MethodSource("provideBoundaryScenarios")
        @DisplayName("[BC] {0}")
        void boundaryTests(BoundaryScenario scenario) {
            Affiliate affiliate = Affiliate.builder()
                .code(scenario.code())
                .commissionRate(scenario.commissionRate())
                .rejectionReason(scenario.rejectionReason())
                .build();

            assertEquals(scenario.code(), affiliate.getCode());
            assertEquals(scenario.commissionRate(), affiliate.getCommissionRate());
        }

        static Stream<BoundaryScenario> provideBoundaryScenarios() {
            return Stream.of(
                new BoundaryScenario("T34: Codigo vazio", "", new BigDecimal("10.00"), null),
                new BoundaryScenario("T35: Codigo muito longo", "A".repeat(100), new BigDecimal("10.00"), null),
                new BoundaryScenario("T36: Razao de rejeicao longa", "CODE", new BigDecimal("10.00"), "R".repeat(1000)),
                new BoundaryScenario("T37: Codigo com espacos", "CODIGO COM ESPACOS", new BigDecimal("10.00"), null),
                new BoundaryScenario("T38: Codigo com emojis", "CODIGO\u2705\u274C", new BigDecimal("10.00"), null),
                new BoundaryScenario("T39: Comissao com decimais", "CODE", new BigDecimal("12.3456"), null)
            );
        }

        record BoundaryScenario(String description, String code, BigDecimal commissionRate, String rejectionReason) {}

        @Test
        @DisplayName("[BC] T40: Todos os campos nulos")
        void allFieldsNull() {
            Affiliate affiliate = Affiliate.builder().build();
            assertNull(affiliate.getId());
            assertNull(affiliate.getUserId());
            assertNull(affiliate.getStatus());
            assertNull(affiliate.getCode());
            assertNull(affiliate.getCommissionRate());
        }
    }

    @Nested
    @DisplayName("Testes de Imutabilidade e Metodos Basicos")
    class BasicMethods {

        @Test
        @DisplayName("[CF] T41: Builder cria objetos independentes")
        void builderCreatesIndependentObjects() {
            Affiliate affiliate1 = Affiliate.builder().code("CODE1").build();
            Affiliate affiliate2 = Affiliate.builder().code("CODE2").build();

            assertNotEquals(affiliate1.getCode(), affiliate2.getCode());
        }

        @Test
        @DisplayName("[CF] T42: toString nao lanca excecao")
        void toStringWorks() {
            Affiliate affiliate = Affiliate.builder()
                .code("TESTCODE")
                .status(AffiliateStatus.APPROVED)
                .build();

            assertNotNull(affiliate.toString());
            assertTrue(affiliate.toString().contains("TESTCODE"));
        }

        @Test
        @DisplayName("[CF] T43: equals e hashCode funcionam")
        void equalsAndHashCode() {
            UUID id = UUID.randomUUID();
            Affiliate affiliate1 = Affiliate.builder().id(id).code("CODE").build();
            Affiliate affiliate2 = Affiliate.builder().id(id).code("CODE").build();

            assertEquals(affiliate1, affiliate2);
            assertEquals(affiliate1.hashCode(), affiliate2.hashCode());
        }

        @Test
        @DisplayName("[CF] T44: equals retorna false para objetos diferentes")
        void equalsReturnsFalseForDifferentObjects() {
            Affiliate affiliate1 = Affiliate.builder().id(UUID.randomUUID()).code("CODE1").build();
            Affiliate affiliate2 = Affiliate.builder().id(UUID.randomUUID()).code("CODE2").build();

            assertNotEquals(affiliate1, affiliate2);
        }
    }
}

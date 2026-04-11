package com.atelie.ecommerce.domain.creator.model;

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
 * DDT Tests for Creator domain model.
 * 
 * <p>Tests cover:</p>
 * <ul>
 *   <li>Happy path scenarios (CF - Caminho Feliz)</li>
 *   <li>Boundary cases (BC - Boundary Cases)</li>
 *   <li>Security tests (SI - Security/Injection)</li>
 *   <li>Error cases (FE - Falhas de Erro)</li>
 * </ul>
 */
class CreatorDDTTest {

    @Nested
    @DisplayName("Criação de Creator")
    class CreateCreator {

        @ParameterizedTest
        @MethodSource("provideValidScenarios")
        @DisplayName("[CF] {0}")
        void createValidCreator(CreatorScenario scenario) {
            Creator creator = Creator.builder()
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

            assertEquals(scenario.id(), creator.getId());
            assertEquals(scenario.userId(), creator.getUserId());
            assertEquals(scenario.status(), creator.getStatus());
            assertEquals(scenario.code(), creator.getCode());
            assertEquals(scenario.commissionRate(), creator.getCommissionRate());
        }

        static Stream<CreatorScenario> provideValidScenarios() {
            LocalDateTime now = LocalDateTime.now();
            return Stream.of(
                new CreatorScenario("T01: Creator PENDING com taxa padrao",
                    UUID.randomUUID(), UUID.randomUUID(), CreatorStatus.PENDING,
                    "CREATOR123", new BigDecimal("10.00"), now, null, now, now),

                new CreatorScenario("T02: Creator APPROVED",
                    UUID.randomUUID(), UUID.randomUUID(), CreatorStatus.APPROVED,
                    "CRABC1234", new BigDecimal("15.00"), now.minusDays(5), now, now, now),

                new CreatorScenario("T03: Creator com taxa minima",
                    UUID.randomUUID(), UUID.randomUUID(), CreatorStatus.APPROVED,
                    "CRMIN", new BigDecimal("0.00"), now, now, now, now),

                new CreatorScenario("T04: Creator com taxa maxima",
                    UUID.randomUUID(), UUID.randomUUID(), CreatorStatus.APPROVED,
                    "CRMAX", new BigDecimal("50.00"), now, now, now, now),

                new CreatorScenario("T05: Creator REJECTED",
                    UUID.randomUUID(), UUID.randomUUID(), CreatorStatus.REJECTED,
                    "CRREJ", new BigDecimal("10.00"), now, null, now, now),

                new CreatorScenario("T06: Creator SUSPENDED",
                    UUID.randomUUID(), UUID.randomUUID(), CreatorStatus.SUSPENDED,
                    "CRSUS", new BigDecimal("12.50"), now.minusDays(10), now.minusDays(5), now, now)
            );
        }

        record CreatorScenario(String description, UUID id, UUID userId, CreatorStatus status,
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
            boolean result = Creator.isValidCommissionRate(scenario.rate());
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
            Creator creator = Creator.builder()
                .status(scenario.status())
                .build();

            assertEquals(scenario.isActive(), creator.isActive());
            assertEquals(scenario.canBeApproved(), creator.canBeApproved());
            assertEquals(scenario.canBeSuspended(), creator.canBeSuspended());
            assertEquals(scenario.canBeReinstated(), creator.canBeReinstated());
        }

        static Stream<StatusScenario> provideStatusScenarios() {
            return Stream.of(
                new StatusScenario("T15: PENDING status", CreatorStatus.PENDING, false, true, false, false),
                new StatusScenario("T16: APPROVED status", CreatorStatus.APPROVED, true, false, true, false),
                new StatusScenario("T17: REJECTED status", CreatorStatus.REJECTED, false, false, false, false),
                new StatusScenario("T18: SUSPENDED status", CreatorStatus.SUSPENDED, false, false, false, true)
            );
        }

        record StatusScenario(String description, CreatorStatus status, boolean isActive,
                             boolean canBeApproved, boolean canBeSuspended, boolean canBeReinstated) {}
    }

    @Nested
    @DisplayName("Geracao de Codigo")
    class CodeGeneration {

        @ParameterizedTest
        @MethodSource("provideCodeGenerationScenarios")
        @DisplayName("[CF/BC] {0}")
        void generateCode(CodeScenario scenario) {
            String code = Creator.generateCode(scenario.baseName());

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
            String code1 = Creator.generateCode("Test");
            String code2 = Creator.generateCode("Test");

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
            Creator creator = Creator.builder()
                .code(scenario.value())
                .rejectionReason(scenario.value())
                .suspensionReason(scenario.value())
                .build();

            assertEquals(scenario.value(), creator.getCode());
            assertEquals(scenario.value(), creator.getRejectionReason());
            assertEquals(scenario.value(), creator.getSuspensionReason());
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
            Creator creator = Creator.builder()
                .code(scenario.code())
                .commissionRate(scenario.commissionRate())
                .rejectionReason(scenario.rejectionReason())
                .build();

            assertEquals(scenario.code(), creator.getCode());
            assertEquals(scenario.commissionRate(), creator.getCommissionRate());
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
            Creator creator = Creator.builder().build();
            assertNull(creator.getId());
            assertNull(creator.getUserId());
            assertNull(creator.getStatus());
            assertNull(creator.getCode());
            assertNull(creator.getCommissionRate());
        }
    }

    @Nested
    @DisplayName("Testes de Imutabilidade e Metodos Basicos")
    class BasicMethods {

        @Test
        @DisplayName("[CF] T41: Builder cria objetos independentes")
        void builderCreatesIndependentObjects() {
            Creator creator1 = Creator.builder().code("CODE1").build();
            Creator creator2 = Creator.builder().code("CODE2").build();

            assertNotEquals(creator1.getCode(), creator2.getCode());
        }

        @Test
        @DisplayName("[CF] T42: toString nao lanca excecao")
        void toStringWorks() {
            Creator creator = Creator.builder()
                .code("TESTCODE")
                .status(CreatorStatus.APPROVED)
                .build();

            assertNotNull(creator.toString());
            assertTrue(creator.toString().contains("TESTCODE"));
        }

        @Test
        @DisplayName("[CF] T43: equals e hashCode funcionam")
        void equalsAndHashCode() {
            UUID id = UUID.randomUUID();
            Creator creator1 = Creator.builder().id(id).code("CODE").build();
            Creator creator2 = Creator.builder().id(id).code("CODE").build();

            assertEquals(creator1, creator2);
            assertEquals(creator1.hashCode(), creator2.hashCode());
        }

        @Test
        @DisplayName("[CF] T44: equals retorna false para objetos diferentes")
        void equalsReturnsFalseForDifferentObjects() {
            Creator creator1 = Creator.builder().id(UUID.randomUUID()).code("CODE1").build();
            Creator creator2 = Creator.builder().id(UUID.randomUUID()).code("CODE2").build();

            assertNotEquals(creator1, creator2);
        }
    }
}

package com.atelie.ecommerce.application.service.catalog.product;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * DDT tests for GtinGeneratorService.
 * Covers: [CF] Happy Path, [BC] Boundary, [SI] Security.
 * Follows data-driven methodology with static final matrices.
 */
@DisplayName("[DDT] GtinGeneratorService - Data-Driven Tests")
class GtinGeneratorServiceDDTTest {

    private GtinGeneratorService gtinService;

    /**
     * DDT matrix record for GTIN validation scenarios.
     * @param description test case description
     * @param expectedPrefix expected first character
     * @param expectedLength expected total length
     * @param securityLevel security risk classification
     */
    record GtinScenario(String description, char expectedPrefix,
            int expectedLength, String securityLevel) {
    }

    /**
     * Static final DDT matrix for GTIN format scenarios.
     */
    static final GtinScenario[] GTIN_FORMAT_MATRIX = {
        new GtinScenario("T01: [CF] EAN-13 starts with 2",
            '2', 13, "LOW"),
        new GtinScenario("T02: [CF] EAN-13 has 13 digits",
            '2', 13, "LOW"),
        new GtinScenario("T03: [CF] EAN-13 contains only digits",
            '2', 13, "LOW")
    };

    @BeforeEach
    void setUp() {
        gtinService = new GtinGeneratorService();
    }

    // ==================== FORMAT TESTS ====================

    @Nested
    @DisplayName("[DDT] GTIN Format Validation")
    class FormatBatch {

        /**
         * Parameterized GTIN format scenarios from DDT matrix.
         * Expects: valid EAN-13 format.
         */
        @ParameterizedTest(name = "{0}")
        @MethodSource("com.atelie.ecommerce.application.service"
                + ".catalog.product.GtinGeneratorServiceDDTTest"
                + "#provideFormatScenarios")
        void generateInternalEan13_FormatValidation(
                GtinScenario scenario) {
            String result = gtinService.generateInternalEan13();

            assertNotNull(result);
            assertEquals(scenario.expectedPrefix(),
                result.charAt(0));
            assertEquals(scenario.expectedLength(),
                result.length());
            assertTrue(result.matches("\\d{13}"),
                "EAN-13 must contain only digits");
        }

        static Stream<GtinScenario> provideFormatScenarios() {
            return Stream.of(GTIN_FORMAT_MATRIX);
        }

        /**
         * [CF] Tests that generated EAN-13 has valid check digit.
         * Expects: check digit matches calculated value.
         */
        @Test
        @DisplayName("T04: [CF] Generated EAN-13 has valid check digit")
        void generateInternalEan13_ValidCheckDigit() {
            String result = gtinService.generateInternalEan13();

            int calculated = calculateCheckDigit(
                result.substring(0, 12));
            int actual = Character.getNumericValue(
                result.charAt(12));

            assertEquals(calculated, actual,
                "Check digit must be valid");
        }

        /**
         * [BC] Tests check digit calculation for known value
         * with remainder 0.
         * Expects: check digit equals 0.
         */
        @Test
        @DisplayName("T05: [BC] Check digit remainder 0 returns 0")
        void calculateCheckDigit_RemainderZero_ReturnsZero() {
            String code = "200000000006";
            int checkDigit = calculateCheckDigit(code);

            assertEquals(0, checkDigit,
                "When remainder is 0, check digit is 0");
        }

        /**
         * [BC] Tests check digit calculation for value
         * with non-zero remainder.
         * Expects: check digit equals 10 - remainder.
         */
        @Test
        @DisplayName("T06: [BC] Check digit non-zero remainder")
        void calculateCheckDigit_NonZeroRemainder_Calculated() {
            String code = "211111111111";
            int checkDigit = calculateCheckDigit(code);
            int sum = 0;
            for (int index = 0; index < code.length(); index++) {
                int digit = Character.getNumericValue(
                    code.charAt(index));
                sum += (index % 2 == 0) ? digit : digit * 3;
            }
            int remainder = sum % 10;
            int expected = (remainder == 0) ? 0 : 10 - remainder;

            assertEquals(expected, checkDigit);
            assertTrue(checkDigit >= 0 && checkDigit <= 9,
                "Check digit must be 0-9");
        }

        /**
         * [BC] Tests that multiple generations produce unique values.
         * Expects: all generated GTINs are unique.
         */
        @RepeatedTest(50)
        @DisplayName("T07: [BC] Multiple generations produce unique values")
        void generateInternalEan13_MultipleCalls_Unique() {
            Set<String> generatedCodes = new HashSet<>();
            for (int index = 0; index < 100; index++) {
                String code =
                    gtinService.generateInternalEan13();
                assertFalse(generatedCodes.contains(code),
                    "Generated code should be unique: " + code);
                generatedCodes.add(code);
            }
            assertEquals(100, generatedCodes.size());
        }

        /**
         * [BC] Tests that check digit is always between 0 and 9.
         * Expects: check digit in valid range.
         */
        @RepeatedTest(20)
        @DisplayName("T08: [BC] Check digit always 0-9")
        void generateInternalEan13_CheckDigitInRange() {
            String result = gtinService.generateInternalEan13();
            int checkDigit = Character.getNumericValue(
                result.charAt(12));

            assertTrue(checkDigit >= 0 && checkDigit <= 9,
                "Check digit must be in range 0-9");
        }

        /**
         * [SI] Tests that generated GTIN is not vulnerable
         * to injection (contains only digits).
         * Expects: no non-digit characters in output.
         */
        @Test
        @DisplayName("T09: [SI] Generated GTIN has no injection chars")
        void generateInternalEan13_NoInjectionChars() {
            for (int index = 0; index < 50; index++) {
                String result =
                    gtinService.generateInternalEan13();
                assertFalse(result.contains("<"),
                    "No HTML tags in GTIN");
                assertFalse(result.contains("'"),
                    "No SQL injection in GTIN");
                assertFalse(result.contains(";"),
                    "No command injection in GTIN");
            }
        }

        /**
         * [BC] Tests that prefix is always '2' (in-house range).
         * Expects: first character is always '2'.
         */
        @RepeatedTest(30)
        @DisplayName("T10: [BC] Prefix always 2 for in-house EAN")
        void generateInternalEan13_AlwaysStartsWith2() {
            String result = gtinService.generateInternalEan13();

            assertEquals('2', result.charAt(0),
                "Internal EAN-13 must start with '2'");
        }
    }

    /**
     * Calculates the EAN-13 check digit for a 12-digit code.
     * @param code the 12-digit code without check digit
     * @return the calculated check digit (0-9)
     */
    private int calculateCheckDigit(String code) {
        int checkSum = 0;
        for (int index = 0; index < code.length(); index++) {
            int digit = Character.getNumericValue(
                code.charAt(index));
            if (index % 2 == 0) {
                checkSum += digit;
            } else {
                checkSum += digit * 3;
            }
        }
        int remainder = checkSum % 10;
        return (remainder == 0) ? 0 : 10 - remainder;
    }
}

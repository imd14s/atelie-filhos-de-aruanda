package com.atelie.ecommerce.application.service.catalog.product;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.RepeatedTest;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("[DDT] GtinGeneratorService - Data-Driven Tests")
class GtinGeneratorServiceDDTTest {

    private GtinGeneratorService gtinGeneratorService;

    @BeforeEach
    void setUp() {
        gtinGeneratorService = new GtinGeneratorService();
    }

    @Test
    @DisplayName("[CF] Generated EAN-13 should start with prefix '2'")
    void generateInternalEan13_StartsWith2_ShouldSucceed() {
        String result = gtinGeneratorService.generateInternalEan13();

        assertNotNull(result);
        assertTrue(result.startsWith("2"), "EAN-13 must start with '2' prefix");
    }

    @Test
    @DisplayName("[CF] Generated EAN-13 should have exactly 13 digits")
    void generateInternalEan13_Has13Digits_ShouldSucceed() {
        String result = gtinGeneratorService.generateInternalEan13();

        assertNotNull(result);
        assertEquals(13, result.length(), "EAN-13 must have exactly 13 digits");
        assertTrue(result.matches("\\d{13}"), "EAN-13 must contain only digits");
    }

    @Test
    @DisplayName("[CF] Generated EAN-13 should have valid check digit")
    void generateInternalEan13_ValidCheckDigit_ShouldSucceed() {
        String result = gtinGeneratorService.generateInternalEan13();

        int calculatedCheckDigit = calculateCheckDigit(result.substring(0, 12));
        int actualCheckDigit = Character.getNumericValue(result.charAt(12));

        assertEquals(calculatedCheckDigit, actualCheckDigit, "Check digit must be valid");
    }

    @RepeatedTest(100)
    @DisplayName("[BC] Multiple generations should produce unique values")
    void generateInternalEan13_MultipleCalls_ShouldProduceUniqueValues() {
        Set<String> generatedCodes = new HashSet<>();
        int iterations = 100;

        for (int i = 0; i < iterations; i++) {
            String code = gtinGeneratorService.generateInternalEan13();
            assertFalse(generatedCodes.contains(code), "Generated code should be unique: " + code);
            generatedCodes.add(code);
        }

        assertEquals(iterations, generatedCodes.size(), "All generated codes should be unique");
    }

    @Test
    @DisplayName("[BC] Check digit calculation for known value - odd positions")
    void calculateCheckDigit_OddPositions_ShouldCalculateCorrectly() {
        String code = "212345678901";
        int expectedCheckDigit = calculateCheckDigit(code);

        assertTrue(expectedCheckDigit >= 0 && expectedCheckDigit <= 9, 
            "Check digit must be between 0 and 9");
    }

    @Test
    @DisplayName("[BC] Check digit calculation - remainder 0 case")
    void calculateCheckDigit_Remainder0_ShouldReturn0() {
        String code = "200000000000";
        int checkDigit = calculateCheckDigitManual(code);

        assertEquals(0, checkDigit, "When remainder is 0, check digit should be 0");
    }

    @Test
    @DisplayName("[BC] Check digit calculation - remainder not 0 case")
    void calculateCheckDigit_RemainderNot0_ShouldReturn10MinusRemainder() {
        String code = "211111111111";
        int checkDigit = calculateCheckDigitManual(code);
        int sum = 0;
        for (int i = 0; i < code.length(); i++) {
            int digit = Character.getNumericValue(code.charAt(i));
            sum += (i % 2 == 0) ? digit : digit * 3;
        }
        int expectedRemainder = sum % 10;
        int expectedCheckDigit = (expectedRemainder == 0) ? 0 : 10 - expectedRemainder;

        assertEquals(expectedCheckDigit, checkDigit);
    }

    private int calculateCheckDigit(String code) {
        int sum = 0;
        for (int i = 0; i < code.length(); i++) {
            int digit = Character.getNumericValue(code.charAt(i));
            if (i % 2 == 0) {
                sum += digit;
            } else {
                sum += digit * 3;
            }
        }
        int remainder = sum % 10;
        return (remainder == 0) ? 0 : 10 - remainder;
    }

    private int calculateCheckDigitManual(String code) {
        int sum = 0;
        for (int i = 0; i < code.length(); i++) {
            int digit = Character.getNumericValue(code.charAt(i));
            if (i % 2 == 0) {
                sum += digit;
            } else {
                sum += digit * 3;
            }
        }
        int remainder = sum % 10;
        return (remainder == 0) ? 0 : 10 - remainder;
    }
}
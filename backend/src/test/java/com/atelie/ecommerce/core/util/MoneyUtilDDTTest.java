package com.atelie.ecommerce.core.util;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

@DisplayName("MoneyUtil DDT Tests")
class MoneyUtilDDTTest {

    @ParameterizedTest(name = "{0}")
    @MethodSource("roundScenarios")
    @DisplayName("[CF] round operations")
    void round_Scenarios(RoundScenario scenario) {
        BigDecimal result = MoneyUtil.round(scenario.value, scenario.scale);
        assertEquals(scenario.expected.setScale(scenario.scale, RoundingMode.HALF_UP), result, scenario.description);
    }

    private static Stream<Arguments> roundScenarios() {
        return Stream.of(
            Arguments.of(new RoundScenario("CF-01", "Round 10.555 to 2 decimals", new BigDecimal("10.555"), 2, new BigDecimal("10.56"))),
            Arguments.of(new RoundScenario("CF-02", "Round 10.554 to 2 decimals", new BigDecimal("10.554"), 2, new BigDecimal("10.55"))),
            Arguments.of(new RoundScenario("CF-03", "Round zero", BigDecimal.ZERO, 2, BigDecimal.ZERO)),
            Arguments.of(new RoundScenario("CF-04", "Round negative", new BigDecimal("-10.555"), 2, new BigDecimal("-10.56"))),
            Arguments.of(new RoundScenario("CF-05", "Round large number", new BigDecimal("1234567.891"), 2, new BigDecimal("1234567.89"))),
            Arguments.of(new RoundScenario("BC-01", "Round null returns zero", null, 2, BigDecimal.ZERO))
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("divideScenarios")
    @DisplayName("[CF] divide operations")
    void divide_Scenarios(DivideScenario scenario) {
        BigDecimal result = MoneyUtil.divide(scenario.dividend, scenario.divisor, scenario.scale);
        assertEquals(scenario.expected.setScale(scenario.scale), result.setScale(scenario.scale), scenario.description);
    }

    private static Stream<Arguments> divideScenarios() {
        return Stream.of(
            Arguments.of(new DivideScenario("CF-01", "100 / 4", new BigDecimal("100"), new BigDecimal("4"), 2, new BigDecimal("25.00"))),
            Arguments.of(new DivideScenario("CF-02", "100 / 3", new BigDecimal("100"), new BigDecimal("3"), 2, new BigDecimal("33.33"))),
            Arguments.of(new DivideScenario("CF-03", "Zero dividend", BigDecimal.ZERO, new BigDecimal("4"), 2, BigDecimal.ZERO)),
            Arguments.of(new DivideScenario("BC-01", "Null divisor returns zero", new BigDecimal("100"), null, 2, BigDecimal.ZERO)),
            Arguments.of(new DivideScenario("BC-02", "Null dividend returns zero", null, new BigDecimal("4"), 2, BigDecimal.ZERO)),
            Arguments.of(new DivideScenario("BC-03", "Division by zero returns zero", new BigDecimal("100"), BigDecimal.ZERO, 2, BigDecimal.ZERO))
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("multiplyScenarios")
    @DisplayName("[CF] multiply operations")
    void multiply_Scenarios(MultiplyScenario scenario) {
        BigDecimal result = MoneyUtil.multiply(scenario.value, scenario.multiplier, scenario.scale);
        assertEquals(scenario.expected.setScale(scenario.scale), result.setScale(scenario.scale), scenario.description);
    }

    private static Stream<Arguments> multiplyScenarios() {
        return Stream.of(
            Arguments.of(new MultiplyScenario("CF-01", "100 * 2", new BigDecimal("100"), new BigDecimal("2"), 2, new BigDecimal("200.00"))),
            Arguments.of(new MultiplyScenario("CF-02", "10.50 * 3.5", new BigDecimal("10.50"), new BigDecimal("3.5"), 2, new BigDecimal("36.75"))),
            Arguments.of(new MultiplyScenario("CF-03", "Zero * any", BigDecimal.ZERO, new BigDecimal("100"), 2, BigDecimal.ZERO)),
            Arguments.of(new MultiplyScenario("BC-01", "Null value returns zero", null, new BigDecimal("2"), 2, BigDecimal.ZERO)),
            Arguments.of(new MultiplyScenario("BC-02", "Null multiplier returns zero", new BigDecimal("100"), null, 2, BigDecimal.ZERO))
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("percentageScenarios")
    @DisplayName("[CF] percentage calculations")
    void percentage_Scenarios(PercentageScenario scenario) {
        BigDecimal result = MoneyUtil.percentage(scenario.value, scenario.percentage);
        assertEquals(scenario.expected.setScale(2), result.setScale(2), scenario.description);
    }

    private static Stream<Arguments> percentageScenarios() {
        return Stream.of(
            Arguments.of(new PercentageScenario("CF-01", "10% of 100", new BigDecimal("100"), new BigDecimal("10"), new BigDecimal("10.00"))),
            Arguments.of(new PercentageScenario("CF-02", "25% of 80", new BigDecimal("80"), new BigDecimal("25"), new BigDecimal("20.00"))),
            Arguments.of(new PercentageScenario("CF-03", "100% of 50", new BigDecimal("50"), new BigDecimal("100"), new BigDecimal("50.00"))),
            Arguments.of(new PercentageScenario("CF-04", "0% of 100", new BigDecimal("100"), new BigDecimal("0"), BigDecimal.ZERO)),
            Arguments.of(new PercentageScenario("BC-01", "Null value returns zero", null, new BigDecimal("10"), BigDecimal.ZERO)),
            Arguments.of(new PercentageScenario("BC-02", "Null percentage returns zero", new BigDecimal("100"), null, BigDecimal.ZERO))
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("formatBRLScenarios")
    @DisplayName("[CF] format BRL currency")
    void formatBRL_Scenarios(FormatCurrencyScenario scenario) {
        String result = MoneyUtil.formatBRL(scenario.value);
        assertTrue(result.contains(scenario.expectedFragment), scenario.description + " - got: " + result);
    }

    private static Stream<Arguments> formatBRLScenarios() {
        return Stream.of(
            Arguments.of(new FormatCurrencyScenario("CF-01", "Format 1000.00", new BigDecimal("1000.00"), "1.000,00")),
            Arguments.of(new FormatCurrencyScenario("CF-02", "Format zero", BigDecimal.ZERO, "0,00")),
            Arguments.of(new FormatCurrencyScenario("CF-03", "Format negative", new BigDecimal("-100.50"), "100,50")),
            Arguments.of(new FormatCurrencyScenario("FE-01", "Format null returns R$ 0,00", null, "0,00"))
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("parseBRLScenarios")
    @DisplayName("[CF] parse BRL currency")
    void parseBRL_Scenarios(ParseCurrencyScenario scenario) {
        BigDecimal result = MoneyUtil.parseBRL(scenario.input);
        assertEquals(scenario.expected.setScale(2), result.setScale(2), scenario.description);
    }

    private static Stream<Arguments> parseBRLScenarios() {
        return Stream.of(
            Arguments.of(new ParseCurrencyScenario("CF-01", "Parse R$ 1.000,00", "R$ 1.000,00", new BigDecimal("1000.00"))),
            Arguments.of(new ParseCurrencyScenario("CF-02", "Parse 1000,00", "1000,00", new BigDecimal("1000.00"))),
            Arguments.of(new ParseCurrencyScenario("CF-03", "Parse 1000.00", "1000.00", new BigDecimal("1000.00"))),
            Arguments.of(new ParseCurrencyScenario("BC-01", "Parse empty returns zero", "", BigDecimal.ZERO)),
            Arguments.of(new ParseCurrencyScenario("BC-02", "Parse null returns zero", null, BigDecimal.ZERO))
        );
    }

    record RoundScenario(String id, String description, BigDecimal value, int scale, BigDecimal expected) {}
    record DivideScenario(String id, String description, BigDecimal dividend, BigDecimal divisor, int scale, BigDecimal expected) {}
    record MultiplyScenario(String id, String description, BigDecimal value, BigDecimal multiplier, int scale, BigDecimal expected) {}
    record PercentageScenario(String id, String description, BigDecimal value, BigDecimal percentage, BigDecimal expected) {}
    record FormatCurrencyScenario(String id, String description, BigDecimal value, String expectedFragment) {}
    record ParseCurrencyScenario(String id, String description, String input, BigDecimal expected) {}
}

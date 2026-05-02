package com.atelie.ecommerce.core.util;

import static org.junit.jupiter.api.Assertions.*;

import static com.atelie.ecommerce.core.util.DateUtil.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

@DisplayName("DateUtil DDT Tests")
class DateUtilDDTTest {

    @ParameterizedTest(name = "{0}")
    @MethodSource("formatDateTimeScenarios")
    @DisplayName("[CF] format LocalDateTime")
    void formatLocalDateTime_Scenarios(FormatDateTimeScenario scenario) {
        String result = DateUtil.format(scenario.dateTime, scenario.pattern);
        assertEquals(scenario.expected, result, scenario.description);
    }

    private static Stream<Arguments> formatDateTimeScenarios() {
        return Stream.of(
            Arguments.of(new FormatDateTimeScenario("CF-01", "Format dd/MM/yyyy", LocalDateTime.of(2024, 6, 15, 14, 30), "dd/MM/yyyy", "15/06/2024")),
            Arguments.of(new FormatDateTimeScenario("CF-02", "Format ISO datetime", LocalDateTime.of(2024, 6, 15, 14, 30), "yyyy-MM-dd'T'HH:mm:ss", "2024-06-15T14:30:00")),
            Arguments.of(new FormatDateTimeScenario("CF-03", "Format custom pattern", LocalDateTime.of(2024, 12, 25, 0, 0), "dd 'de' MMMM 'de' yyyy", "25 de dezembro de 2024")),
            Arguments.of(new FormatDateTimeScenario("FE-01", "Format null returns null", null, "dd/MM/yyyy", null))
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("formatDateScenarios")
    @DisplayName("[CF] format LocalDate")
    void formatLocalDate_Scenarios(FormatDateScenario scenario) {
        String result = DateUtil.format(scenario.date, scenario.pattern);
        assertEquals(scenario.expected, result, scenario.description);
    }

    private static Stream<Arguments> formatDateScenarios() {
        return Stream.of(
            Arguments.of(new FormatDateScenario("CF-01", "Format date standard", LocalDate.of(2024, 6, 15), "dd/MM/yyyy", "15/06/2024")),
            Arguments.of(new FormatDateScenario("CF-02", "Format date ISO", LocalDate.of(2024, 6, 15), "yyyy-MM-dd", "2024-06-15")),
            Arguments.of(new FormatDateScenario("FE-01", "Format null returns null", null, "dd/MM/yyyy", null))
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("parseScenarios")
    @DisplayName("[CF] parse datetime")
    void parse_Scenarios(ParseScenario scenario) {
        LocalDateTime result = DateUtil.parse(scenario.input, scenario.pattern);
        assertEquals(scenario.expected, result, scenario.description);
    }

    private static Stream<Arguments> parseScenarios() {
        return Stream.of(
            Arguments.of(new ParseScenario("CF-01", "Parse dd/MM/yyyy", "15/06/2024", "dd/MM/yyyy", LocalDateTime.of(2024, 6, 15, 0, 0))),
            Arguments.of(new ParseScenario("CF-02", "Parse with time", "15/06/2024 14:30:00", "dd/MM/yyyy HH:mm:ss", LocalDateTime.of(2024, 6, 15, 14, 30))),
            Arguments.of(new ParseScenario("FE-01", "Parse null returns null", null, "dd/MM/yyyy", null)),
            Arguments.of(new ParseScenario("FE-02", "Parse invalid returns null", "invalid-date", "dd/MM/yyyy", null))
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("timezoneScenarios")
    @DisplayName("[CF] timezone conversion")
    void timezone_Scenarios(TimezoneScenario scenario) {
        ZonedDateTime result = DateUtil.toBrasilia(scenario.input);
        if (scenario.expectedZone != null) {
            assertNotNull(result);
            assertEquals(scenario.expectedZone, result.getZone());
            assertEquals(scenario.expectedHour, result.getHour());
        } else {
            assertNull(result);
        }
    }

    private static Stream<Arguments> timezoneScenarios() {
        return Stream.of(
            Arguments.of(new TimezoneScenario("CF-01", "To Brasilia timezone", LocalDateTime.of(2024, 6, 15, 14, 0), ZoneId.of("America/Sao_Paulo"), 14)),
            Arguments.of(new TimezoneScenario("CF-02", "Associate BRT timezone (mapping)", LocalDateTime.of(2024, 6, 15, 18, 0), ZoneId.of("America/Sao_Paulo"), 18)),
            Arguments.of(new TimezoneScenario("FE-01", "Null returns null", null, null, 0))
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("daysBetweenScenarios")
    @DisplayName("[BC] days between")
    void daysBetween_Scenarios(DaysBetweenScenario scenario) {
        long result = DateUtil.daysBetween(scenario.start, scenario.endParam);
        assertEquals(scenario.expected, result, scenario.description);
    }

    private static Stream<Arguments> daysBetweenScenarios() {
        return Stream.of(
            Arguments.of(new DaysBetweenScenario("BC-01", "Exact 30 days", LocalDate.of(2024, 1, 1), LocalDate.of(2024, 1, 31), 30)),
            Arguments.of(new DaysBetweenScenario("BC-02", "Same day = 0", LocalDate.of(2024, 1, 1), LocalDate.of(2024, 1, 1), 0)),
            Arguments.of(new DaysBetweenScenario("BC-03", "Negative when reversed", LocalDate.of(2024, 1, 31), LocalDate.of(2024, 1, 1), -30)),
            Arguments.of(new DaysBetweenScenario("BC-04", "One leap year", LocalDate.of(2024, 1, 1), LocalDate.of(2025, 1, 1), 366)),
            Arguments.of(new DaysBetweenScenario("FE-01", "Null start returns 0", null, LocalDate.of(2024, 1, 31), 0)),
            Arguments.of(new DaysBetweenScenario("FE-02", "Null end returns 0", LocalDate.of(2024, 1, 1), null, 0))
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("valentinesDayScenarios")
    @DisplayName("[CF] Valentine's Day detection")
    void valentinesDay_Scenarios(SpecialDateScenario scenario) {
        boolean result = DateUtil.isValentinesDay(scenario.date);
        assertEquals(scenario.expected, result, scenario.description);
    }

    private static Stream<Arguments> valentinesDayScenarios() {
        return Stream.of(
            Arguments.of(new SpecialDateScenario("CF-01", "Valentine's Day 2024", LocalDate.of(2024, 2, 14), true)),
            Arguments.of(new SpecialDateScenario("CF-02", "Not Valentine's Day", LocalDate.of(2024, 2, 15), false)),
            Arguments.of(new SpecialDateScenario("CF-03", "Valentine's Day 2025", LocalDate.of(2025, 2, 14), true)),
            Arguments.of(new SpecialDateScenario("FE-01", "Null date", null, false))
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("blackFridayScenarios")
    @DisplayName("[CF] Black Friday detection")
    void blackFriday_Scenarios(SpecialDateScenario scenario) {
        boolean result = DateUtil.isBlackFriday(scenario.date);
        assertEquals(scenario.expected, result, scenario.description);
    }

    private static Stream<Arguments> blackFridayScenarios() {
        return Stream.of(
            Arguments.of(new SpecialDateScenario("CF-01", "Black Friday 2024", LocalDate.of(2024, 11, 29), true)),
            Arguments.of(new SpecialDateScenario("CF-02", "Not Black Friday", LocalDate.of(2024, 11, 28), false)),
            Arguments.of(new SpecialDateScenario("CF-03", "Black Friday 2023", LocalDate.of(2023, 11, 24), true)),
            Arguments.of(new SpecialDateScenario("FE-01", "Null date", null, false))
        );
    }

    record FormatDateTimeScenario(String id, String description, LocalDateTime dateTime, String pattern, String expected) {}
    record FormatDateScenario(String id, String description, LocalDate date, String pattern, String expected) {}
    record ParseScenario(String id, String description, String input, String pattern, LocalDateTime expected) {}
    record TimezoneScenario(String id, String description, LocalDateTime input, ZoneId expectedZone, int expectedHour) {}
    record DaysBetweenScenario(String id, String description, LocalDate start, LocalDate endParam, long expected) {}
    record SpecialDateScenario(String id, String description, LocalDate date, boolean expected) {}
}

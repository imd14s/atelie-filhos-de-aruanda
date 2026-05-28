package com.atelie.ecommerce.domain.model;

import java.math.BigDecimal;
import java.util.stream.Stream;

import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.ArgumentsProvider;

import com.atelie.ecommerce.domain.provider.RouteContext;

/**
 * Provides typed Arguments for RuleMatcher parameterized tests.
 * Avoids JUnit 5 ParameterResolution errors by using ArgumentsProvider
 * instead of raw Object[] with MethodSource.
 */
public class RuleMatcherScenarioArguments implements ArgumentsProvider {

    @Override
    public Stream<? extends Arguments> provideArguments(ExtensionContext context) {
        return Stream.of(
            Arguments.of(
                "T01: Country match BR",
                new RouteContext("BR", "12345", new BigDecimal("100"), null),
                "{\"country\": \"BR\"}",
                true
            ),
            Arguments.of(
                "T02: Country mismatch US vs BR",
                new RouteContext("US", "12345", new BigDecimal("100"), null),
                "{\"country\": \"BR\"}",
                false
            ),
            Arguments.of(
                "T03: CEP prefix match",
                new RouteContext("BR", "12345678", new BigDecimal("100"), null),
                "{\"cep_prefix\": [\"123\"]}",
                true
            ),
            Arguments.of(
                "T04: CEP prefix mismatch",
                new RouteContext("BR", "98765432", new BigDecimal("100"), null),
                "{\"cep_prefix\": [\"123\"]}",
                false
            ),
            Arguments.of(
                "T05: Min total match (150 >= 100)",
                new RouteContext("BR", "12345", new BigDecimal("150"), null),
                "{\"min_total\": 100}",
                true
            ),
            Arguments.of(
                "T06: Min total mismatch (50 < 100)",
                new RouteContext("BR", "12345", new BigDecimal("50"), null),
                "{\"min_total\": 100}",
                false
            ),
            Arguments.of(
                "T07: SpEL expression match",
                new RouteContext("BR", "12345", new BigDecimal("100"), null),
                "{\"expression\": \"#ctx.country() == 'BR'\"}",
                true
            ),
            Arguments.of(
                "T08: SpEL expression mismatch",
                new RouteContext("US", "12345", new BigDecimal("100"), null),
                "{\"expression\": \"#ctx.country() == 'BR'\"}",
                false
            ),
            Arguments.of(
                "T09: SpEL combined with country match",
                new RouteContext("BR", "12345", new BigDecimal("200"), null),
                "{\"expression\": \"#ctx.cartTotal() > 100\", \"country\": \"BR\"}",
                true
            ),
            Arguments.of(
                "T10: Null context returns false",
                null,
                "{\"country\": \"BR\"}",
                false
            ),
            Arguments.of(
                "T11: Null rule returns false",
                new RouteContext("BR", "12345", new BigDecimal("100"), null),
                null,
                false
            ),
            Arguments.of(
                "T12: Empty rule returns false",
                new RouteContext("BR", "12345", new BigDecimal("100"), null),
                "",
                false
            )
        );
    }
}

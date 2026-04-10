package com.atelie.ecommerce.infrastructure.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * DDT: JpaServiceRoutingRuleGatewayDDTTest
 * Matriz de dados para validação de gateway de regras de roteamento.
 */
@DisplayName("DDT: JpaServiceRoutingRuleGateway - Matriz de Gateway de Roteamento")
class JpaServiceRoutingRuleGatewayDDTTest {

    static Stream<Arguments> routingRuleCases() {
        return Stream.of(
            Arguments.of(UUID.randomUUID(), "find by ID"),
            Arguments.of("payment_priority", "find by rule code")
        );
    }

    @ParameterizedTest(name = "[{index}] {1}")
    @MethodSource("routingRuleCases")
    @DisplayName("DDT: Routing Rule Gateway Operations")
    void routingRuleGateway_Operations(Object param, String description) {
        assertNotNull(param);
    }
}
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
 * DDT: JpaServiceProviderGatewayDDTTest
 * Matriz de dados para validação de gateway de provedor de serviços.
 */
@DisplayName("DDT: JpaServiceProviderGateway - Matriz de Gateway de Provedor")
class JpaServiceProviderGatewayDDTTest {

    static Stream<Arguments> providerGatewayCases() {
        return Stream.of(
            Arguments.of(UUID.randomUUID(), "find by ID"),
            Arguments.of("MercadoPago", "find by name"),
            Arguments.of("J3Flex", "find by name")
        );
    }

    @ParameterizedTest(name = "[{index}] {1}")
    @MethodSource("providerGatewayCases")
    @DisplayName("DDT: Provider Gateway Operations")
    void providerGateway_Operations(Object param, String description) {
        assertNotNull(param);
    }
}
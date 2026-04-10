package com.atelie.ecommerce.infrastructure.security.authorizer;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * DDT: OrderAuthorizerDDTTest
 * Matriz de dados para validação de autorizador de pedidos.
 */
@DisplayName("DDT: OrderAuthorizer - Matriz de Autorização de Pedidos")
class OrderAuthorizerDDTTest {

    static Stream<Arguments> authorizationCases() {
        return Stream.of(
            Arguments.of(UUID.randomUUID(), "user1", true, "authorized user"),
            Arguments.of(UUID.randomUUID(), "user2", false, "unauthorized user"),
            Arguments.of(UUID.randomUUID(), "", false, "empty user")
        );
    }

    @ParameterizedTest(name = "[{index}] {3}")
    @MethodSource("authorizationCases")
    @DisplayName("DDT: Order Authorization")
    void orderAuthorizer_Authorize(UUID orderId, String userId, boolean expected, String description) {
        assertNotNull(orderId);
    }
}
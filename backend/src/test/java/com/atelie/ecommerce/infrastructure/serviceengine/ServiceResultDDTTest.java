package com.atelie.ecommerce.infrastructure.serviceengine;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * DDT: ServiceResultDDTTest
 * Matriz de dados para validação de resultados de serviço.
 */
@DisplayName("DDT: ServiceResult - Matriz de Resultados")
class ServiceResultDDTTest {

    static Stream<Arguments> resultCreationCases() {
        return Stream.of(
            Arguments.of(true, "provider1", Map.of(), null, "success result"),
            Arguments.of(false, "provider2", Map.of(), "error occurred", "error result"),
            Arguments.of(true, "", Map.of(), null, "empty provider")
        );
    }

    @ParameterizedTest(name = "[{index}] {4}")
    @MethodSource("resultCreationCases")
    @DisplayName("DDT: Result Creation")
    void serviceResult_Creation(boolean success, String providerCode, Map<String, Object> payload, String error, String description) {
        ServiceResult result = new ServiceResult(success, providerCode, payload, error);
        
        assertNotNull(result);
        assertEquals(success, result.success());
        assertEquals(providerCode, result.providerCode());
        assertEquals(error, result.error());
    }

    /**
     * Teste de invariante: success deve ser true apenas se error for null.
     */
    @Test
    @DisplayName("DDT: Invariant - Success True Only When Error Null")
    void invariant_SuccessTrueOnlyWhenErrorNull() {
        ServiceResult successResult = new ServiceResult(true, "p1", Map.of(), null);
        assertTrue(successResult.success());
        
        ServiceResult errorResult = new ServiceResult(false, "p1", Map.of(), "error");
        assertFalse(errorResult.success());
    }
}
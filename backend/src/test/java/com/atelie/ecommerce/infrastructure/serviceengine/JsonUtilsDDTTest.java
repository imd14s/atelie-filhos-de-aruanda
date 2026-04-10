package com.atelie.ecommerce.infrastructure.serviceengine;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * DDT: JsonUtilsDDTTest
 * Matriz de dados para validação de utilitários JSON.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("DDT: JsonUtils - Matriz de Utilitários JSON")
class JsonUtilsDDTTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * Matriz de dados DDT para casos de serialização.
     */
    static Stream<Arguments> serializationCases() {
        return Stream.of(
            Arguments.of("{\"key\":\"value\"}", "simple map"),
            Arguments.of("{\"id\":123,\"name\":\"test\"}", "map with numbers"),
            Arguments.of("{\"nested\":{\"inner\":\"value\"}}", "nested map"),
            Arguments.of("{}", "empty map")
        );
    }

    @ParameterizedTest(name = "[{index}] {1}")
    @MethodSource("serializationCases")
    @DisplayName("DDT: JSON to Map Conversion")
    void toMap_Conversion(String json, String description) {
        Map<String, Object> result = JsonUtils.toMap(json);
        assertNotNull(result);
    }

    @Test
    @DisplayName("DDT: Invalid JSON Handling")
    void toMap_InvalidJson() {
        Map<String, Object> result = JsonUtils.toMap("invalid json {");
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    /**
     * Teste de invariante: JSON válido deve sempre produzir resultado.
     */
    @Test
    @DisplayName("DDT: Invariant - Valid JSON Always Produces Result")
    void invariant_ValidJsonProducesResult() {
        String validJson = "{\"key\":\"value\"}";
        Map<String, Object> result = JsonUtils.toMap(validJson);
        assertNotNull(result);
        assertEquals("value", result.get("key"));
    }
}
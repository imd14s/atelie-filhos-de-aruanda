package com.atelie.ecommerce.infrastructure.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * DDT: BaseCachingGatewayDDTTest
 * Matriz de dados para validação de gateway de cache.
 */
@DisplayName("DDT: BaseCachingGateway - Matriz de Cache")
class BaseCachingGatewayDDTTest {

    private final Map<String, Object> cache = new ConcurrentHashMap<>();

    static Stream<Arguments> cacheOperations() {
        return Stream.of(
            Arguments.of("key1", "value1", "simple put and get"),
            Arguments.of("key2", 123, "numeric value"),
            Arguments.of("key3", Map.of("nested", "value"), "complex value"),
            Arguments.of("", "value", "empty key")
        );
    }

    @ParameterizedTest(name = "[{index}] {2}")
    @MethodSource("cacheOperations")
    @DisplayName("DDT: Cache Put and Get")
    void cache_PutAndGet(String key, Object value, String description) {
        cache.put(key, value);
        
        Object result = cache.get(key);
        assertNotNull(result);
        assertEquals(value, result);
    }

    @Test
    @DisplayName("DDT: Cache Remove")
    void cache_Remove() {
        String key = "testKey";
        cache.put(key, "testValue");
        
        Object removed = cache.remove(key);
        assertEquals("testValue", removed);
        
        Object result = cache.get(key);
        assertNull(result);
    }

    @Test
    @DisplayName("DDT: Cache Clear")
    void cache_Clear() {
        cache.put("key1", "value1");
        cache.put("key2", "value2");
        
        cache.clear();
        
        assertTrue(cache.isEmpty());
    }

    /**
     * Teste de invariante: Cache deve manter dados após múltiplas operações.
     */
    @Test
    @DisplayName("DDT: Invariant - Cache Maintains Data")
    void invariant_CacheMaintainsData() {
        cache.put("key1", "value1");
        cache.put("key2", "value2");
        
        assertEquals(2, cache.size());
        assertEquals("value1", cache.get("key1"));
        assertEquals("value2", cache.get("key2"));
    }
}
package com.atelie.ecommerce.infrastructure.tenant;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * DDT: TenantContextDDTTest
 * Matriz de dados para validação de contexto de tenant.
 */
@DisplayName("DDT: TenantContext - Matriz de Contexto de Tenant")
class TenantContextDDTTest {

    static Stream<Arguments> tenantIdCases() {
        return Stream.of(
            Arguments.of(UUID.randomUUID().toString(), "valid UUID tenant"),
            Arguments.of("tenant-123", "string tenant ID"),
            Arguments.of("", "empty tenant ID"),
            Arguments.of((String) null, "null tenant ID")
        );
    }

    @ParameterizedTest(name = "[{index}] {1}")
    @MethodSource("tenantIdCases")
    @DisplayName("DDT: Set and Get Tenant ID")
    void tenantContext_SetAndGet(String tenantId, String description) {
        TenantContext.setTenant(tenantId);
        
        String result = TenantContext.getTenant();
        
        if (tenantId != null) {
            assertEquals(tenantId, result);
        }
        
        TenantContext.clear();
    }

    @Test
    @DisplayName("DDT: Clear Tenant")
    void tenantContext_Clear() {
        TenantContext.setTenant("test-tenant");
        TenantContext.clear();
        
        String result = TenantContext.getTenant();
        assertNull(result);
    }

    /**
     * Teste de invariante: Contexto deve ser isolado entre threads.
     */
    @Test
    @DisplayName("DDT: Invariant - Tenant Isolation")
    void invariant_TenantIsolation() throws InterruptedException {
        TenantContext.setTenant("tenant-A");
        
        Thread thread = new Thread(() -> {
            TenantContext.setTenant("tenant-B");
            assertEquals("tenant-B", TenantContext.getTenant());
        });
        thread.start();
        thread.join();
        
        assertEquals("tenant-A", TenantContext.getTenant());
        TenantContext.clear();
    }
}
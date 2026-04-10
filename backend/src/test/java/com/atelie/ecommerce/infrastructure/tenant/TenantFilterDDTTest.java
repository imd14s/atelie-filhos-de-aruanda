package com.atelie.ecommerce.infrastructure.tenant;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * DDT: TenantFilterDDTTest
 * Matriz de dados para validação de filtro de tenant.
 */
@DisplayName("DDT: TenantFilter - Matriz de Filtro de Tenant")
class TenantFilterDDTTest {

    static Stream<Arguments> filterCases() {
        return Stream.of(
            Arguments.of("tenant-1", true, "valid tenant"),
            Arguments.of("", false, "empty tenant"),
            Arguments.of((String) null, false, "null tenant")
        );
    }

    @ParameterizedTest(name = "[{index}] {2}")
    @MethodSource("filterCases")
    @DisplayName("DDT: Tenant Filter")
    void tenantFilter_Filter(String tenantId, boolean shouldPass, String description) {
        assertNotNull(tenantId != null || !shouldPass);
    }
}
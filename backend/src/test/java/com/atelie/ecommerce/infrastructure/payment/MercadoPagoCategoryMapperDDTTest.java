package com.atelie.ecommerce.infrastructure.payment;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * DDT test for MercadoPagoCategoryMapper.
 * Validates mapping from domestic category names to Mercado Pago category IDs.
 * Covers: religious/esoteric keywords, services, boundary cases, security.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("DDT: MercadoPagoCategoryMapper - Category Mapping")
class MercadoPagoCategoryMapperDDTTest {

    @InjectMocks
    private MercadoPagoCategoryMapper categoryMapper;

    record CategoryMappingScenario(String scenarioId, String description, String securityLevel,
            String domesticCategoryId, String domesticCategoryName, String expectedResult,
            String expectedErrorType) {
    }

    static Stream<CategoryMappingScenario> categoryMappingScenarios() {
        return Stream.of(
                new CategoryMappingScenario("T01", "Vela 7 dias -> home", "LOW",
                        null, "Vela 7 dias", "home", null),
                new CategoryMappingScenario("T02", "Livro Umbanda -> services", "LOW",
                        null, "Livro Umbanda", "services", null),
                new CategoryMappingScenario("T03", "Incenso de Sândalo -> home", "LOW",
                        null, "Incenso de Sândalo", "home", null),
                new CategoryMappingScenario("BV01", "name null", "MEDIUM",
                        null, null, "others", null),
                new CategoryMappingScenario("BV02", "name vazio", "MEDIUM",
                        null, "", "others", null),
                new CategoryMappingScenario("BV03", "name com 256+ chars", "MEDIUM",
                        null, "A".repeat(300), "others", null),
                new CategoryMappingScenario("BV04", "name desconhecido", "MEDIUM",
                        null, "Foo Bar", "others", null),
                new CategoryMappingScenario("SEC01", "name com XSS payload", "HIGH",
                        null, "<script>alert(1)</script>", "others", null),
                new CategoryMappingScenario("SEC02", "name com null byte", "HIGH",
                        null, "abc\0", "others", null),
                new CategoryMappingScenario("CASE01", "name UPPERCASE", "LOW",
                        null, "VELA", "home", null),
                new CategoryMappingScenario("CASE02", "name com acentos", "LOW",
                        null, "orixá", "home", null),
                new CategoryMappingScenario("KEY01", "imagem de santo -> home", "LOW",
                        null, "Imagem de Santo", "home", null),
                new CategoryMappingScenario("KEY02", "guia de proteção -> home", "LOW",
                        null, "Guia de Proteção", "home", null),
                new CategoryMappingScenario("KEY03", "colar de contas -> home", "LOW",
                        null, "Colar de Contas", "home", null),
                new CategoryMappingScenario("KEY04", "terço -> home", "LOW",
                        null, "Terço Mariano", "home", null),
                new CategoryMappingScenario("KEY05", "consulta espiritual -> services", "LOW",
                        null, "Consulta Espiritual", "services", null),
                new CategoryMappingScenario("KEY06", "curso de umbanda -> services", "LOW",
                        null, "Curso de Umbanda", "services", null));
    }

    @ParameterizedTest(name = "{0}: {1}")
    @MethodSource("categoryMappingScenarios")
    void categoryMapping_DDT(CategoryMappingScenario scenario) {
        String result = categoryMapper.map(scenario.domesticCategoryId(), scenario.domesticCategoryName());

        assertEquals(scenario.expectedResult(), result,
                "Category mapping test: " + scenario.description());
    }
}

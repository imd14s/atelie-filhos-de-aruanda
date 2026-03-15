package com.atelie.ecommerce.application.service.shipping;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 🕵️ Análise de Fronteiras e Mutações:
 * - O objetivo é garantir que o CEP "01001-001" seja equivalente a "01001001".
 * - A função deve lidar com null, strings vazias e CEPs com caracteres especiais e espaços.
 * - Mutação prevista: Falha na normalização ao ignorar espaços em branco antes da regex.
 */
class J3FlexCepServiceTest {

    private final J3FlexCepService cepService = new J3FlexCepService();

    /**
     * 📦 Matriz de Dados (DDT) para normalização de CEP.
     */
    record NormalizeCepTestCase(String input, String expected, String scenario) {}

    static Stream<NormalizeCepTestCase> normalizeCepProvider() {
        return Stream.of(
            new NormalizeCepTestCase("01001-001", "01001001", "CEP com hífen"),
            new NormalizeCepTestCase("01.001-001", "01001001", "CEP com ponto e hífen"),
            new NormalizeCepTestCase(" 01001001 ", "01001001", "CEP com espaços"),
            new NormalizeCepTestCase("01001001", "01001001", "CEP limpo"),
            new NormalizeCepTestCase(null, "", "Entrada nula"),
            new NormalizeCepTestCase("", "", "Entrada vazia"),
            new NormalizeCepTestCase("ABC12345-678", "12345678", "CEP com letras (apenas números restam)")
        );
    }

    @ParameterizedTest
    @MethodSource("normalizeCepProvider")
    @DisplayName("🗺️ Mapa de Cenários: Validação de Normalização de CEP")
    void shouldNormalizeCepCorrectly(NormalizeCepTestCase testCase) {
        // Usa reflexão para acessar o método privado ou testa via comportamento (isEligible)
        // Como o objetivo é testar a lógica interna de normalização em isolamento:
        String result = invokeNormalizeCep(testCase.input());
        assertEquals(testCase.expected(), result, "Falha no cenário: " + testCase.scenario());
    }

    private String invokeNormalizeCep(String cep) {
        try {
            var method = J3FlexCepService.class.getDeclaredMethod("normalizeCep", String.class);
            method.setAccessible(true);
            return (String) method.invoke(cepService, cep);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}

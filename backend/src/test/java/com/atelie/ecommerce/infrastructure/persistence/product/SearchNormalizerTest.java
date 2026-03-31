package com.atelie.ecommerce.infrastructure.persistence.product;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Arquiteto QA: SearchNormalizer - DDT & Boundary Analysis")
class SearchNormalizerTest {

    record NormalizationCase(String description, String input, String expectedOutput) {}
    record TokenizationCase(String description, String input, List<String> expectedTokens) {}
    record EscapeCase(String description, String input, String expectedOutput) {}

    static Stream<NormalizationCase> normalizationMatrix() {
        return Stream.of(
                // [Caminhos Felizes]
                new NormalizationCase("Deve remover acentos comuns", "Exú", "exu"),
                new NormalizationCase("Deve lidar com cedilha e til", "Coração", "coracao"),
                new NormalizationCase("Deve transformar em minúscula", "VELA DE 7 DIAS", "vela de 7 dias"),
                // [Limites/Edge Cases]
                new NormalizationCase("Input null deve retornar vazio", null, ""),
                new NormalizationCase("Input vazio deve retornar vazio", "", ""),
                new NormalizationCase("Espaços seguidos devem ser mantidos, mas trimmed", "   vela   ", "vela")
        );
    }

    @ParameterizedTest(name = "[{index}] {0} - input: \"{1}\" => esperado: \"{2}\"")
    @MethodSource("normalizationMatrix")
    void testNormalize(NormalizationCase testCase) {
        String result = SearchNormalizer.normalize(testCase.input());
        assertThat(result).isEqualTo(testCase.expectedOutput());
    }

    static Stream<TokenizationCase> tokenizationMatrix() {
        return Stream.of(
                // [Caminhos Felizes]
                new TokenizationCase("Tokenização simples", "vela branca", List.of("vela", "branca")),
                new TokenizationCase("Remoção de stop words", "vela de 7 dias", List.of("vela", "7", "dias")),
                new TokenizationCase("Normalização embutida", "Tridente de Exú", List.of("tridente", "exu")),
                // [Limites/Edge Cases]
                new TokenizationCase("Apenas stop words", "de da do e a", List.of()),
                new TokenizationCase("Múltiplos espaços nulos", "vela    branca", List.of("vela", "branca")),
                new TokenizationCase("Null fallback", null, List.of())
        );
    }

    @ParameterizedTest(name = "[{index}] {0} - input: \"{1}\" => esperado: {2}")
    @MethodSource("tokenizationMatrix")
    void testTokenize(TokenizationCase testCase) {
        List<String> result = SearchNormalizer.tokenize(testCase.input());
        assertThat(result)
                .usingRecursiveComparison() // Asserção Anti-Mutação / Deep Equals
                .isEqualTo(testCase.expectedTokens());
    }

    static Stream<EscapeCase> escapeMatrix() {
        return Stream.of(
                new EscapeCase("Sem caracteres especiais", "vela", "vela"),
                new EscapeCase("Porcentagem (Coringa LIKE)", "vela%7", "vela\\%7"),
                new EscapeCase("Underline (Coringa LIKE)", "vela_7", "vela\\_7"),
                new EscapeCase("Contra-barra existente", "a\\b", "a\\\\b"),
                new EscapeCase("Múltiplos caracteres", "%vela_branca%", "\\%vela\\_branca\\%")
        );
    }

    @ParameterizedTest(name = "[{index}] {0} - input: \"{1}\" => esperado: \"{2}\"")
    @MethodSource("escapeMatrix")
    void testEscapeLikePattern(EscapeCase testCase) {
        String result = SearchNormalizer.escapeLikePattern(testCase.input());
        assertThat(result).isEqualTo(testCase.expectedOutput());
    }
}

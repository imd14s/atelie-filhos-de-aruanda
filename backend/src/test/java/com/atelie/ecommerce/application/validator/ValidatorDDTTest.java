package com.atelie.ecommerce.application.validator;

import static org.junit.jupiter.api.Assertions.*;

import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

@DisplayName("[SEG-10] Validator DDT Tests - CPF/CNPJ")
class ValidatorDDTTest {

	private ValidCPFValidator cpfValidator;
	private ValidCNPJValidator cnpjValidator;

	@BeforeEach
	void setUp() {
		cpfValidator = new ValidCPFValidator();
		cnpjValidator = new ValidCNPJValidator();
	}

	private static Stream<Arguments> cpfMatrix() {
		return Stream.of(
			Arguments.of("T01-CF", "CPF válido com dígitos corretos", "12345678909", true),
			Arguments.of("T02-CF", "CPF válido com zeros à esquerda", "00000000191", true),
			Arguments.of("T03-ER", "CPF com dígitos verificadores inválidos", "12345678900", false),
			Arguments.of("T04-ER", "CPF com apenas um dígito", "1", false),
			Arguments.of("T05-ER", "CPF com todos dígitos iguais", "11111111111", false),
			Arguments.of("T06-ER", "CPF sequencial 99999999999", "99999999999", false),
			Arguments.of("T07-BC", "CPF com 10 dígitos", "1234567890", false),
			Arguments.of("T08-BC", "CPF com 12 dígitos", "123456789012", false),
			Arguments.of("T09-BC", "CPF nulo é válido (isenção)", null, true),
			Arguments.of("T10-BC", "CPF vazio é válido (isenção)", "", true),
			Arguments.of("T11-BC", "CPF com formatação", "123.456.789-09", true),
			Arguments.of("T12-ER", "CPF com letras", "1234567890A", false),
			Arguments.of("T13-ER", "CPF com caracteres especiais", "1234567890@", false)
		);
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("cpfMatrix")
	@DisplayName("Validação de CPF")
	void cpfValidation_DDT(String id, String description, String cpf, boolean expected) {
		boolean result = cpfValidator.isValid(cpf, null);
		assertEquals(expected, result, "[%s] %s".formatted(id, description));
	}

	private static Stream<Arguments> cnpjMatrix() {
		return Stream.of(
			Arguments.of("T01-CF", "CNPJ válido padrão antigo", "11222333000181", true),
			Arguments.of("T02-CF", "CNPJ válido com zeros", "00000000000191", true),
			Arguments.of("T03-ER", "CNPJ com dígitos verificadores inválidos", "11222333000100", false),
			Arguments.of("T04-ER", "CNPJ com menos de 14 dígitos", "112223330001", false),
			Arguments.of("T05-ER", "CNPJ sequencial (00000000000000)", "00000000000000", false),
			Arguments.of("T06-BC", "CNPJ com formatação", "11.222.333/0001-81", true),
			Arguments.of("T07-BC", "CNPJ nulo é válido (isenção)", null, true),
			Arguments.of("T08-BC", "CNPJ vazio é válido (isenção)", "", true),
			Arguments.of("T09-ER", "CNPJ com letras no DV (inválido)", "11222333AA01XX", false)
		);
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("cnpjMatrix")
	@DisplayName("Validação de CNPJ")
	void cnpjValidation_DDT(String id, String description, String cnpj, boolean expected) {
		boolean result = cnpjValidator.isValid(cnpj, null);
		assertEquals(expected, result, "[%s] %s".formatted(id, description));
	}

	@Test
	@DisplayName("[BC] Validador de CPF não lança exceptions")
	void cpfValidator_ShouldHandleInputsGracefully() {
		boolean result1 = cpfValidator.isValid("ABC", null);
		boolean result2 = cpfValidator.isValid("", null);
		boolean result3 = cpfValidator.isValid("123", null);
		assertFalse(result1);
		assertTrue(result2);
		assertFalse(result3);
	}

    @Test
    @DisplayName("[BC] Validador de CNPJ não lança exceptions")
    void cnpjValidator_ShouldHandleInputsGracefully() {
        assertFalse(cnpjValidator.isValid("ABC", null));
        assertTrue(cnpjValidator.isValid(null, null));
    }

    static Stream<Arguments> cpfEdgeCases() {
        return Stream.of(
                Arguments.of("T14-BC", "CPF com 11 dígitos todos iguais", "11111111111", false),
                Arguments.of("T15-BC", "CPF com 11 dígitos todos 9", "99999999999", false),
                Arguments.of("T16-BC", "CPF com espaço em branco", "123456789 09", false),
                Arguments.of("T17-BC", "CPF com hífen", "123456789-09", true),
                Arguments.of("T18-BC", "CPF com ponto e hífen", "123.456.789-09", true),
                Arguments.of("T19-BC", "CPF com máscara completa", "123.456.789-09", true),
                Arguments.of("T20-ER", "CPF com caractere especial no final", "1234567890!", false),
                Arguments.of("T21-ER", "CPF com símbolo", "123456789@9", false)
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("cpfEdgeCases")
    @DisplayName("Validação de CPF - Casos de borda adicionais")
    void cpfEdgeCases_DDT(String id, String description, String cpf, boolean expected) {
        boolean result = cpfValidator.isValid(cpf, null);
        assertEquals(expected, result, "[%s] %s".formatted(id, description));
    }

    static Stream<Arguments> cnpjEdgeCases() {
        return Stream.of(
                Arguments.of("T10-BC", "CNPJ com formatação completa", "11.222.333/0001-81", true),
                Arguments.of("T11-BC", "CNPJ com hífen", "112223330001-81", true),
                Arguments.of("T12-BC", "CNPJ com pontos", "11.222.333000181", true),
                Arguments.of("T13-ER", "CNPJ com espaço em branco", "11222333 000181", false),
                Arguments.of("T14-BC", "CNPJ alfanumérico válido (com letras)", "ABC12345000191", true),
                Arguments.of("T15-BC", "CNPJ alfanumérico com formatação", "AB.C12345/0001-91", true),
                Arguments.of("T16-ER", "CNPJ com primeiro DV não numérico", "112223330001A1", false),
                Arguments.of("T17-ER", "CNPJ com segundo DV não numérico", "1122233300011A", false)
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("cnpjEdgeCases")
    @DisplayName("Validação de CNPJ - Casos de borda adicionais")
    void cnpjEdgeCases_DDT(String id, String description, String cnpj, boolean expected) {
        boolean result = cnpjValidator.isValid(cnpj, null);
        assertEquals(expected, result, "[%s] %s".formatted(id, description));
    }
}

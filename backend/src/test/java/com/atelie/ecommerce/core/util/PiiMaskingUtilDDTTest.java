package com.atelie.ecommerce.core.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

@DisplayName("PiiMaskingUtil DDT Tests")
class PiiMaskingUtilDDTTest {

	@ParameterizedTest(name = "{0}")
	@MethodSource("emailScenarios")
	@DisplayName("[SD] maskEmail")
	void maskEmail_Scenarios(String description, String input, String expected) {
		assertEquals(expected, PiiMaskingUtil.maskEmail(input), description);
	}

	private static Stream<Arguments> emailScenarios() {
		return Stream.of(
			Arguments.of("CF-01 e-mail comum", "joao@dominio.com", "j***@dominio.com"),
			Arguments.of("CF-02 preserva domínio", "maria.silva@gmail.com", "m***@gmail.com"),
			Arguments.of("BC-01 nulo", null, "***"),
			Arguments.of("BC-02 vazio", "   ", "***"),
			Arguments.of("BC-03 sem local part", "@dominio.com", "***"),
			Arguments.of("BC-04 sem arroba", "semarroba", "***"),
			Arguments.of("BC-05 termina em arroba", "user@", "***")
		);
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("documentScenarios")
	@DisplayName("[SD] maskDocument")
	void maskDocument_Scenarios(String description, String input, String expected) {
		assertEquals(expected, PiiMaskingUtil.maskDocument(input), description);
	}

	private static Stream<Arguments> documentScenarios() {
		return Stream.of(
			Arguments.of("CF-01 CPF sem pontuação", "12345678901", "***.***.***-01"),
			Arguments.of("CF-02 CPF com pontuação", "123.456.789-01", "***.***.***-01"),
			Arguments.of("CF-03 CNPJ", "12345678000199", "**.***.***/****-99"),
			Arguments.of("BC-01 nulo", null, "***"),
			Arguments.of("BC-02 curto demais", "1", "***"),
			Arguments.of("BC-03 tamanho atípico", "12345", "***45")
		);
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("phoneScenarios")
	@DisplayName("[SD] maskPhone")
	void maskPhone_Scenarios(String description, String input, String expected) {
		assertEquals(expected, PiiMaskingUtil.maskPhone(input), description);
	}

	private static Stream<Arguments> phoneScenarios() {
		return Stream.of(
			Arguments.of("CF-01 celular com DDD", "11963212172", "****2172"),
			Arguments.of("CF-02 com pontuação", "(11) 95348-2232", "****2232"),
			Arguments.of("BC-01 nulo", null, "***"),
			Arguments.of("BC-02 curto demais", "123", "***")
		);
	}

	@Test
	@DisplayName("[SD] dente: o valor bruto NUNCA aparece no resultado mascarado")
	void masking_neverLeaksRawValue() {
		String rawCpf = "52998224725";
		String rawEmail = "fulano.detal@empresa.com.br";
		String rawPhone = "11999887766";

		assertFalse(PiiMaskingUtil.maskDocument(rawCpf).contains(rawCpf), "CPF bruto vazou");
		assertFalse(PiiMaskingUtil.maskEmail(rawEmail).contains("fulano.detal"), "local part do e-mail vazou");
		assertFalse(PiiMaskingUtil.maskPhone(rawPhone).contains(rawPhone), "telefone bruto vazou");
	}
}

package com.atelie.ecommerce.infrastructure.serviceengine.util;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * DDT: DriverConfigReaderDDTTest Matriz de dados para validação de leitor de configuração de driver.
 */
@DisplayName("DDT: DriverConfigReader - Matriz de Leitura de Config")
class DriverConfigReaderDDTTest {

	@ParameterizedTest(name = "{index} => {2}")
	@MethodSource("stringScenarios")
	@DisplayName("DDT: String Config Reading Scenarios")
	void configReader_ReadString(Map<String, Object> config, String key, String description, String expectedValue,
			Class<? extends Throwable> expectedException) {
		if (expectedException != null) {
			assertThrows(expectedException, () -> DriverConfigReader.requireString(config, key));
		} else {
			assertEquals(expectedValue, DriverConfigReader.requireString(config, key));
		}
	}

	static Stream<Arguments> stringScenarios() {
		return Stream.of(
				Arguments.of(Map.of("k1", "v1"), "k1", "[CF] Existing key", "v1", null),
				Arguments.of(Map.of(), "k1", "[ER] Missing key", null, IllegalArgumentException.class),
				Arguments.of(Map.of("k1", 123), "k1", "[BC] Numeric to string conversion", "123", null));
	}

	@ParameterizedTest(name = "{index} => {2}")
	@MethodSource("bigDecimalScenarios")
	@DisplayName("DDT: BigDecimal Config Reading Scenarios")
	void configReader_ReadBigDecimal(Map<String, Object> config, String key, String description,
			BigDecimal expectedValue, Class<? extends Throwable> expectedException) {
		if (expectedException != null) {
			assertThrows(expectedException, () -> DriverConfigReader.requireBigDecimal(config, key));
		} else {
			assertEquals(expectedValue, DriverConfigReader.requireBigDecimal(config, key));
		}
	}

	static Stream<Arguments> bigDecimalScenarios() {
		return Stream.of(
				Arguments.of(Map.of("k1", "10.50"), "k1", "[CF] String to BigDecimal", new BigDecimal("10.50"), null),
				Arguments.of(Map.of("k1", 100), "k1", "[BC] Integer to BigDecimal", new BigDecimal("100"), null),
				Arguments.of(Map.of("k1", "invalid"), "k1", "[ER] Invalid decimal string", null,
						IllegalArgumentException.class),
				Arguments.of(Map.of(), "k1", "[ER] Missing mandatory decimal key", null,
						IllegalArgumentException.class));
	}

	@ParameterizedTest(name = "{index} => {2}")
	@MethodSource("optionalScenarios")
	@DisplayName("DDT: Optional String Reading Scenarios")
	void configReader_OptionalString(Map<String, Object> config, String key, String description, String def,
			String expected) {
		assertEquals(expected, DriverConfigReader.optionalString(config, key, def));
	}

	static Stream<Arguments> optionalScenarios() {
		return Stream.of(
				Arguments.of(Map.of("k1", "v1"), "k1", "[CF] Present key", "def", "v1"),
				Arguments.of(Map.of(), "k1", "[BC] Absent key returns default", "def", "def"));
	}
}

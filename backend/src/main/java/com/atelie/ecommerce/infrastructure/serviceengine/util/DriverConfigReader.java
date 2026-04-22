package com.atelie.ecommerce.infrastructure.serviceengine.util;

import java.math.BigDecimal;
import java.util.Map;

public final class DriverConfigReader {

	private DriverConfigReader() {
	}

	public static BigDecimal requireBigDecimal(Map<String, Object> config, String configKey) {
		Object value = config.get(configKey);
		if (value == null) {
			throw new IllegalArgumentException("Config obrigatória ausente: '" + configKey + "'");
		}
		try {
			return new BigDecimal(String.valueOf(value));
        } catch (Exception exception) {
            throw new IllegalArgumentException("Config inválida para '" + configKey + "': valor='" + value + "'");
        }
	}

	public static String optionalString(Map<String, Object> config, String configKey, String defaultValue) {
		Object value = config.get(configKey);
		if (value == null)
			return defaultValue;
		String stringValue = String.valueOf(value);
		return stringValue == null ? defaultValue : stringValue;
	}

	public static String requireString(Map<String, Object> config, String configKey) {
		Object value = config.get(configKey);
		if (value == null) {
			throw new IllegalArgumentException("Config obrigatória ausente: '" + configKey + "'");
		}
		return String.valueOf(value);
	}

	public static String requireNonBlank(String value, String fieldName) {
		if (value == null || value.isBlank()) {
			throw new IllegalArgumentException("Campo obrigatório ausente: '" + fieldName + "'");
		}
		return value;
	}

public static BigDecimal requireMoney(Object value, String fieldName) {
    if (value == null) {
      throw new IllegalArgumentException("Campo obrigatório ausente: '" + fieldName + "'");
    }
    if (value instanceof BigDecimal bigDecimalValue)
      return bigDecimalValue;
    try {
      return new BigDecimal(String.valueOf(value));
        } catch (Exception exception) {
            throw new IllegalArgumentException("Campo inválido '" + fieldName + "': valor='" + value + "'");
        }
  }
}

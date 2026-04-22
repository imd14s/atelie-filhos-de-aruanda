package com.atelie.ecommerce.infrastructure.serviceengine.util;

import java.math.BigDecimal;
import java.util.Map;

public final class DriverConfigReader {

	private DriverConfigReader() {
	}

public static BigDecimal requireBigDecimal(Map<String, Object> config, String key) {
    Object value = config.get(key);
    if (value == null) {
      throw new IllegalArgumentException("Config obrigatória ausente: '" + key + "'");
    }
    try {
      return new BigDecimal(String.valueOf(value));
    } catch (Exception e) {
      throw new IllegalArgumentException("Config inválida para '" + key + "': valor='" + value + "'");
    }
  }

  public static String optionalString(Map<String, Object> config, String key, String defaultValue) {
    Object value = config.get(key);
    if (value == null)
      return defaultValue;
    String stringValue = String.valueOf(value);
    return stringValue == null ? defaultValue : stringValue;
  }

  public static String requireString(Map<String, Object> config, String key) {
    Object value = config.get(key);
    if (value == null) {
      throw new IllegalArgumentException("Config obrigatória ausente: '" + key + "'");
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
    } catch (Exception e) {
      throw new IllegalArgumentException("Campo inválido '" + fieldName + "': valor='" + value + "'");
    }
  }
}

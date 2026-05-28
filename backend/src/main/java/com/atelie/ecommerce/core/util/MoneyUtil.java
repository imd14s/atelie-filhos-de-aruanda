package com.atelie.ecommerce.core.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.Locale;

public final class MoneyUtil {

    private static final int DEFAULT_SCALE = 2;
    private static final RoundingMode DEFAULT_ROUNDING_MODE = RoundingMode.HALF_UP;
    private static final Locale BRAZIL_LOCALE = new Locale("pt", "BR");

    private MoneyUtil() {
    }

    public static BigDecimal round(BigDecimal value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }
        return value.setScale(DEFAULT_SCALE, DEFAULT_ROUNDING_MODE);
    }

    public static BigDecimal round(BigDecimal value, int scale) {
        if (value == null) {
            return BigDecimal.ZERO.setScale(scale);
        }
        return value.setScale(scale, DEFAULT_ROUNDING_MODE);
    }

    public static BigDecimal round(BigDecimal value, int scale, RoundingMode roundingMode) {
        if (value == null) {
            return BigDecimal.ZERO.setScale(scale);
        }
        return value.setScale(scale, roundingMode);
    }

    public static BigDecimal divide(BigDecimal dividend, BigDecimal divisor) {
        if (dividend == null || divisor == null || divisor.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }
        return dividend.divide(divisor, DEFAULT_SCALE + 2, DEFAULT_ROUNDING_MODE)
                .setScale(DEFAULT_SCALE, DEFAULT_ROUNDING_MODE);
    }

    public static BigDecimal divide(BigDecimal dividend, BigDecimal divisor, int scale) {
        if (dividend == null || divisor == null || divisor.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO.setScale(scale);
        }
        return dividend.divide(divisor, scale + 2, DEFAULT_ROUNDING_MODE)
                .setScale(scale, DEFAULT_ROUNDING_MODE);
    }

    public static BigDecimal multiply(BigDecimal value, BigDecimal multiplier) {
        if (value == null || multiplier == null) {
            return BigDecimal.ZERO;
        }
        return value.multiply(multiplier).setScale(DEFAULT_SCALE, DEFAULT_ROUNDING_MODE);
    }

    public static BigDecimal multiply(BigDecimal value, BigDecimal multiplier, int scale) {
        if (value == null || multiplier == null) {
            return BigDecimal.ZERO.setScale(scale);
        }
        return value.multiply(multiplier).setScale(scale, DEFAULT_ROUNDING_MODE);
    }

    public static BigDecimal percentage(BigDecimal value, BigDecimal percentage) {
        if (value == null || percentage == null) {
            return BigDecimal.ZERO;
        }
        BigDecimal factor = percentage.divide(BigDecimal.valueOf(100), DEFAULT_SCALE + 2, DEFAULT_ROUNDING_MODE);
        return value.multiply(factor).setScale(DEFAULT_SCALE, DEFAULT_ROUNDING_MODE);
    }

    public static String formatBRL(BigDecimal value) {
        if (value == null) {
            value = BigDecimal.ZERO;
        }
        NumberFormat format = NumberFormat.getCurrencyInstance(BRAZIL_LOCALE);
        return format.format(value);
    }

    public static String format(BigDecimal value, Locale locale) {
        if (value == null) {
            value = BigDecimal.ZERO;
        }
        NumberFormat format = NumberFormat.getCurrencyInstance(locale != null ? locale : BRAZIL_LOCALE);
        return format.format(value);
    }

    public static BigDecimal parseBRL(String value) {
        if (value == null || value.isBlank()) {
            return BigDecimal.ZERO;
        }
        // Remove símbolos de moeda e espaços
        String cleaned = value.replaceAll("[^\\d,.-]", "");
        
        // Se houver pontos e vírgulas, assume que o ponto é milhar e vírgula é decimal
        if (cleaned.contains(".") && cleaned.contains(",")) {
            cleaned = cleaned.replace(".", "").replace(",", ".");
        } else if (cleaned.contains(",")) {
            // Se houver apenas vírgula, assume que é o decimal
            cleaned = cleaned.replace(",", ".");
        }
        
        try {
            return new BigDecimal(cleaned).setScale(DEFAULT_SCALE, DEFAULT_ROUNDING_MODE);
        } catch (NumberFormatException exception) {
            return BigDecimal.ZERO;
        }
    }
}
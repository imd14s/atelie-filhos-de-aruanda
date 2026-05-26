package com.atelie.ecommerce.core.util;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Utilitario de data/hora com fuso horario de Brasilia (America/Sao_Paulo) como padrao.
 * Fornece constantes de zona, metodos de conveniencia para obter o horario atual
 * no fuso de Brasilia, e funcoes de formatacao/conversao.
 */
public final class DateUtil {

    public static final String DEFAULT_PATTERN = "dd/MM/yyyy";
    public static final String DATETIME_PATTERN = "dd/MM/yyyy HH:mm:ss";
    public static final String ISO_PATTERN = "yyyy-MM-dd";
    public static final String ISO_DATETIME_PATTERN = "yyyy-MM-dd'T'HH:mm:ss";

    public static final ZoneId ZONE_BRASILIA = ZoneId.of("America/Sao_Paulo");
    public static final ZoneId ZONE_UTC = ZoneId.of("UTC");
    public static final TimeZone TIME_ZONE_BRASILIA = TimeZone.getTimeZone("America/Sao_Paulo");

    /**
     * Retorna o horario atual de Brasilia como LocalDateTime.
     * Substitui LocalDateTime.now() para garantir fuso consistente.
     * @return LocalDateTime atual no fuso America/Sao_Paulo
     */
    public static LocalDateTime now() {
        return LocalDateTime.now(ZONE_BRASILIA);
    }

    /**
     * Retorna o horario atual de Brasilia como OffsetDateTime com offset -03:00.
     * Substitui OffsetDateTime.now() para garantir fuso consistente.
     * @return OffsetDateTime atual no fuso America/Sao_Paulo
     */
    public static OffsetDateTime nowOffset() {
        return OffsetDateTime.now(ZONE_BRASILIA);
    }

    private static final Locale LOCALE_PT_BR = new Locale("pt", "BR");

    private DateUtil() {
    }

    public static String format(LocalDateTime dateTime) {
        return format(dateTime, DEFAULT_PATTERN);
    }

    public static String format(LocalDateTime dateTime, String pattern) {
        if (dateTime == null) {
            return null;
        }
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern(pattern, LOCALE_PT_BR);
        return dateTime.format(formatter);
    }

    public static String format(LocalDate date) {
        return format(date, DEFAULT_PATTERN);
    }

    public static String format(LocalDate date, String pattern) {
        if (date == null) {
            return null;
        }
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern(pattern, LOCALE_PT_BR);
        return date.format(formatter);
    }

    public static LocalDateTime parse(String dateTimeStr) {
        return parse(dateTimeStr, DEFAULT_PATTERN);
    }

    public static LocalDateTime parse(String dateTimeStr, String pattern) {
        if (dateTimeStr == null || dateTimeStr.isBlank()) {
            return null;
        }
        try {
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern(pattern, LOCALE_PT_BR);
            return LocalDateTime.parse(dateTimeStr, formatter);
        } catch (Exception exception) {
            try {
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern(pattern, LOCALE_PT_BR);
                return LocalDate.parse(dateTimeStr, formatter).atStartOfDay();
            } catch (Exception nestedException) {
                return null;
            }
        }
    }

    public static LocalDate parseDate(String dateStr) {
        return parseDate(dateStr, DEFAULT_PATTERN);
    }

    public static LocalDate parseDate(String dateStr, String pattern) {
        if (dateStr == null || dateStr.isBlank()) {
            return null;
        }
        try {
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern(pattern, LOCALE_PT_BR);
            return LocalDate.parse(dateStr, formatter);
        } catch (Exception exception) {
            return null;
        }
    }

    public static ZonedDateTime toBrasilia(LocalDateTime dateTime) {
        if (dateTime == null) {
            return null;
        }
        return dateTime.atZone(ZONE_BRASILIA);
    }

    public static ZonedDateTime toUTC(LocalDateTime dateTime) {
        if (dateTime == null) {
            return null;
        }
        return dateTime.atZone(ZONE_UTC);
    }

    public static LocalDateTime toBrasiliaTime(ZonedDateTime zonedDateTime) {
        if (zonedDateTime == null) {
            return null;
        }
        return zonedDateTime.withZoneSameInstant(ZONE_BRASILIA).toLocalDateTime();
    }

    public static LocalDateTime toUTCTime(ZonedDateTime zonedDateTime) {
        if (zonedDateTime == null) {
            return null;
        }
        return zonedDateTime.withZoneSameInstant(ZONE_UTC).toLocalDateTime();
    }

    public static long daysBetween(LocalDate startDate, LocalDate endDate) {
        if (startDate == null || endDate == null) {
            return 0;
        }
        return ChronoUnit.DAYS.between(startDate, endDate);
    }

    public static long hoursBetween(LocalDateTime startDateTime, LocalDateTime endDateTime) {
        if (startDateTime == null || endDateTime == null) {
            return 0;
        }
        return ChronoUnit.HOURS.between(startDateTime, endDateTime);
    }

    public static boolean isValentinesDay(LocalDate date) {
        if (date == null) {
            return false;
        }
        return date.getMonthValue() == 2 && date.getDayOfMonth() == 14;
    }

    public static boolean isBlackFriday(LocalDate date) {
        if (date == null) {
            return false;
        }
        if (date.getMonthValue() != 11) {
            return false;
        }
        LocalDate thanksgiving = getFourthThursdayOfNovember(date.getYear());
        LocalDate blackFriday = thanksgiving.plusDays(1);
        return date.equals(blackFriday);
    }

    public static LocalDate getFourthThursdayOfNovember(int year) {
        LocalDate date = LocalDate.of(year, 11, 1);
        int thursdayCount = 0;
        while (date.getMonthValue() == 11) {
            if (date.getDayOfWeek().getValue() == 4) {
                thursdayCount++;
                if (thursdayCount == 4) {
                    return date;
                }
            }
            date = date.plusDays(1);
        }
        return null;
    }

    public static String getDayOfWeekName(LocalDate date) {
        if (date == null) {
            return null;
        }
        return date.getDayOfWeek().getDisplayName(TextStyle.FULL, LOCALE_PT_BR);
    }

    public static String getMonthName(LocalDate date) {
        if (date == null) {
            return null;
        }
        return date.getMonth().getDisplayName(TextStyle.FULL, LOCALE_PT_BR);
    }
}
package com.atelie.ecommerce.infrastructure.security;

import java.util.regex.Pattern;

/**
 * Input Sanitizer for preventing XSS, SQL Injection, and other security vulnerabilities.
 * 
 * This class provides methods to sanitize and validate user inputs to prevent
 * common security attacks such as Cross-Site Scripting (XSS) and SQL Injection.
 * 
 * Security Level: CRITICAL
 * 
 * @author Atelie Security Team
 * @version 1.0
 */
public class InputSanitizer {

    // XSS Attack Patterns
    private static final Pattern XSS_SCRIPT_PATTERN = Pattern.compile(
        "<script[^>]*>.*?</script>|<script.*?>|</script>",
        Pattern.CASE_INSENSITIVE | Pattern.DOTALL
    );
    
    private static final Pattern XSS_EVENT_PATTERN = Pattern.compile(
        "\\bon\\w+\\s*=",
        Pattern.CASE_INSENSITIVE
    );
    
    private static final Pattern XSS_HTML_TAGS = Pattern.compile(
        "<(iframe|object|embed|form|input|button|textarea|select|link|meta|base|img)[^>]*>",
        Pattern.CASE_INSENSITIVE
    );

    // SQL Injection Patterns
    private static final Pattern SQL_DROP_PATTERN = Pattern.compile(
        "(\\bDROP\\b|\\bDELETE\\b|\\bTRUNCATE\\b|\\bALTER\\b)\\s+(TABLE|DATABASE|INDEX|VIEW)",
        Pattern.CASE_INSENSITIVE
    );
    
    private static final Pattern SQL_UNION_PATTERN = Pattern.compile(
        "\\bUNION\\s+(ALL\\s+)?\\bSELECT\\b",
        Pattern.CASE_INSENSITIVE
    );
    
    private static final Pattern SQL_COMMENT_PATTERN = Pattern.compile(
        "(--|#|/\\*|\\*/)",
        Pattern.CASE_INSENSITIVE
    );
    
    private static final Pattern SQL_COMMAND_PATTERN = Pattern.compile(
        "(\\bOR\\b|\\bAND\\b)\\s+['\"]?\\d+['\"]?\\s*=\\s*['\"]?\\d+",
        Pattern.CASE_INSENSITIVE
    );

    /**
     * Sanitizes a string input by removing potentially dangerous content.
     * 
     * @param input The raw input string to sanitize
     * @return Sanitized string safe for storage and display
     * @throws IllegalArgumentException if input contains malicious content
     */
    public static String sanitize(String input) {
        if (input == null || input.trim().isEmpty()) {
            return "";
        }

        String sanitized = input.trim();

        // Check for XSS attacks
        if (containsXSS(sanitized)) {
            throw new IllegalArgumentException("Input contains XSS attack patterns");
        }

        // Check for SQL Injection attacks
        if (containsSQLInjection(sanitized)) {
            throw new IllegalArgumentException("Input contains SQL injection patterns");
        }

        // Escape HTML special characters
        sanitized = escapeHtml(sanitized);

        return sanitized;
    }

    /**
     * Checks if the input contains XSS attack patterns.
     * 
     * @param input The input string to check
     * @return true if XSS patterns detected, false otherwise
     */
    public static boolean containsXSS(String input) {
        if (input == null || input.isEmpty()) {
            return false;
        }

        return XSS_SCRIPT_PATTERN.matcher(input).find() ||
               XSS_EVENT_PATTERN.matcher(input).find() ||
               XSS_HTML_TAGS.matcher(input).find() ||
               input.toLowerCase().contains("javascript:");
    }

    /**
     * Checks if the input contains SQL injection patterns.
     * 
     * @param input The input string to check
     * @return true if SQL injection patterns detected, false otherwise
     */
    public static boolean containsSQLInjection(String input) {
        if (input == null || input.isEmpty()) {
            return false;
        }

        return SQL_DROP_PATTERN.matcher(input).find() ||
               SQL_UNION_PATTERN.matcher(input).find() ||
               SQL_COMMENT_PATTERN.matcher(input).find() ||
               SQL_COMMAND_PATTERN.matcher(input).find();
    }

    /**
     * Escapes HTML special characters to prevent XSS attacks.
     * 
     * @param input The input string to escape
     * @return Escaped string with HTML entities
     */
    public static String escapeHtml(String input) {
        if (input == null || input.isEmpty()) {
            return input;
        }

        return input
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#x27;")
            .replace("/", "&#x2F;");
    }

    /**
     * Validates and sanitizes an email address.
     * 
     * @param email The email to validate
     * @return Sanitized email
     * @throws IllegalArgumentException if email is invalid
     */
    public static String sanitizeEmail(String email) {
        if (email == null || email.trim().isEmpty()) {
            throw new IllegalArgumentException("Email is required");
        }

        String sanitized = email.trim().toLowerCase();

        // Basic email pattern
        if (!sanitized.matches("^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$")) {
            throw new IllegalArgumentException("Invalid email format");
        }

        return sanitized;
    }

    /**
     * Validates and sanitizes a name field.
     * 
     * @param name The name to validate
     * @param fieldName The field name for error messages
     * @param minLength Minimum allowed length
     * @param maxLength Maximum allowed length
     * @return Sanitized name
     * @throws IllegalArgumentException if name is invalid
     */
    public static String sanitizeName(String name, String fieldName, int minLength, int maxLength) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException(fieldName + " is required");
        }

        String trimmed = name.trim();

        if (trimmed.length() < minLength) {
            throw new IllegalArgumentException(fieldName + " must be at least " + minLength + " characters");
        }

        if (trimmed.length() > maxLength) {
            throw new IllegalArgumentException(fieldName + " must not exceed " + maxLength + " characters");
        }

        if (containsXSS(trimmed) || containsSQLInjection(trimmed)) {
            throw new IllegalArgumentException(fieldName + " contains invalid characters");
        }

        // Allow letters, numbers, spaces, accents, and basic punctuation
        // Supports Portuguese, Spanish, and English names
        if (!trimmed.matches("^[a-zA-Z0-9\\s.,'\\-À-ÿ]+$")) {
            throw new IllegalArgumentException(fieldName + " contains invalid characters");
        }

        return trimmed;
    }

    /**
     * Sanitizes a numeric input.
     * 
     * @param value The numeric value to validate
     * @param fieldName The field name for error messages
     * @param minValue Minimum allowed value
     * @param maxValue Maximum allowed value
     * @return Validated number
     * @throws IllegalArgumentException if value is out of range
     */
    public static Double sanitizeNumber(Double value, String fieldName, Double minValue, Double maxValue) {
        if (value == null) {
            throw new IllegalArgumentException(fieldName + " is required");
        }

        if (value < minValue || value > maxValue) {
            throw new IllegalArgumentException(fieldName + " must be between " + minValue + " and " + maxValue);
        }

        return value;
    }
}

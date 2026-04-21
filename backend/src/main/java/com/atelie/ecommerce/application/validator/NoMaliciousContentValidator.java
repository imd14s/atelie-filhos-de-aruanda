package com.atelie.ecommerce.application.validator;

import java.util.regex.Pattern;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import org.springframework.stereotype.Component;

@Component
public class NoMaliciousContentValidator implements ConstraintValidator<NoMaliciousContent, String> {

    private static final Pattern SQL_INJECTION_PATTERN = Pattern.compile(
        "(?i)(('|(\\-\\-))|(;\\s*(drop|delete|insert|update|exec|execute|select|union|create|alter|truncate))|" +
        "(\\b(or|and)\\b\\s+['\"]?\\d+['\"]?\\s*=\\s*['\"]?\\d+)|" +
        "(\\b(or|and)\\b\\s+['\"]?[a-z]+['\"]?\\s*=\\s*['\"]?[a-z]+))",
        Pattern.CASE_INSENSITIVE
    );

    private static final Pattern XSS_PATTERN = Pattern.compile(
        "(?i)<\\s*script|<\\s*img[^>]+onerror|<\\s*iframe|javascript:|on(load|error|click|mouse)\\s*=|" +
        "<\\s*body[^>]+onload|<\\s*input[^>]+onfocus|expression\\s*\\(|<\\s*link[^>]+href\\s*=\\s*['\"]?javascript",
        Pattern.CASE_INSENSITIVE
    );

    private static final Pattern PATH_TRAVERSAL_PATTERN = Pattern.compile(
        "(\\.\\./|\\.\\\\|%2e%2e%2f|%2e%2e/|\\.\\.%2f|%2e%2e%5c)",
        Pattern.CASE_INSENSITIVE
    );

    private static final Pattern HTML_INJECTION_PATTERN = Pattern.compile(
        "(?i)<\\s*/?\\s*(script|iframe|object|embed|applet|meta|link|style|base|form|input|button|textarea|select)" +
        "(\\s|>|/>)",
        Pattern.CASE_INSENSITIVE
    );

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null || value.isBlank()) {
            return true;
        }

        if (SQL_INJECTION_PATTERN.matcher(value).find()) {
            buildConstraintViolation(context, "Tentativa de SQL injection detectada");
            return false;
        }

        if (XSS_PATTERN.matcher(value).find()) {
            buildConstraintViolation(context, "Tentativa de XSS detectada");
            return false;
        }

        if (PATH_TRAVERSAL_PATTERN.matcher(value).find()) {
            buildConstraintViolation(context, "Tentativa de path traversal detectada");
            return false;
        }

        if (HTML_INJECTION_PATTERN.matcher(value).find()) {
            buildConstraintViolation(context, "HTML não permitido neste campo");
            return false;
        }

        return true;
    }

    private void buildConstraintViolation(ConstraintValidatorContext context, String message) {
        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate(message).addConstraintViolation();
    }
}

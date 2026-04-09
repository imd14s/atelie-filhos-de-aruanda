package com.atelie.ecommerce.application.validator;

import jakarta.validation.ConstraintValidatorContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class NoMaliciousContentValidatorTest {

    private NoMaliciousContentValidator validator;
    private ConstraintValidatorContext context;

    @BeforeEach
    void setUp() {
        validator = new NoMaliciousContentValidator();
        context = mock(ConstraintValidatorContext.class);
        when(context.buildConstraintViolationWithTemplate(org.mockito.ArgumentMatchers.anyString()))
            .thenReturn(mock(ConstraintValidatorContext.ConstraintViolationBuilder.class));
    }

    @Test
    @DisplayName("Null value should be valid")
    void nullValueShouldBeValid() {
        assertTrue(validator.isValid(null, context));
    }

    @Test
    @DisplayName("Empty string should be valid")
    void emptyStringShouldBeValid() {
        assertTrue(validator.isValid("", context));
    }

    @Test
    @DisplayName("Blank string should be valid")
    void blankStringShouldBeValid() {
        assertTrue(validator.isValid("   ", context));
    }

    @Test
    @DisplayName("Normal text should be valid")
    void normalTextShouldBeValid() {
        assertTrue(validator.isValid("Este é um título de artigo normal", context));
    }

    @Test
    @DisplayName("Text with special characters should be valid")
    void textWithSpecialCharactersShouldBeValid() {
        assertTrue(validator.isValid("Como usar nossos produtos? - Guia completo!", context));
    }

    @Test
    @DisplayName("SQL injection DROP TABLE should be invalid")
    void sqlInjectionDropTableShouldBeInvalid() {
        assertFalse(validator.isValid("'; DROP TABLE blog_posts;--", context));
    }

    @Test
    @DisplayName("SQL injection OR 1=1 should be invalid")
    void sqlInjectionOrOneEqualsOneShouldBeInvalid() {
        assertFalse(validator.isValid("' OR '1'='1", context));
    }

    @Test
    @DisplayName("XSS script tag should be invalid")
    void xssScriptTagShouldBeInvalid() {
        assertFalse(validator.isValid("<script>alert('xss')</script>", context));
    }

    @Test
    @DisplayName("XSS img onerror should be invalid")
    void xssImgOnerrorShouldBeInvalid() {
        assertFalse(validator.isValid("<img src=x onerror=alert(1)>", context));
    }

    @Test
    @DisplayName("XSS javascript protocol should be invalid")
    void xssJavascriptProtocolShouldBeInvalid() {
        assertFalse(validator.isValid("javascript:alert(1)", context));
    }

    @Test
    @DisplayName("Path traversal should be invalid")
    void pathTraversalShouldBeInvalid() {
        assertFalse(validator.isValid("../../../etc/passwd", context));
    }

    @Test
    @DisplayName("HTML injection iframe should be invalid")
    void htmlInjectionIframeShouldBeInvalid() {
        assertFalse(validator.isValid("<iframe src='evil.com'>", context));
    }

    @Test
    @DisplayName("Text with accents should be valid")
    void textWithAccentsShouldBeValid() {
        assertTrue(validator.isValid("Comoção e ação: um guia prático", context));
    }

    @Test
    @DisplayName("Text with numbers should be valid")
    void textWithNumbersShouldBeValid() {
        assertTrue(validator.isValid("Top 10 dicas para 2024", context));
    }

    @Test
    @DisplayName("Text with parentheses and brackets should be valid")
    void textWithParenthesesAndBracketsShouldBeValid() {
        assertTrue(validator.isValid("Entendendo o método [TEST] (versão 2.0)", context));
    }

    @ParameterizedTest
    @MethodSource("provideMaliciousInputs")
    @DisplayName("Malicious inputs should be invalid: {0}")
    void maliciousInputsShouldBeInvalid(String description, String input) {
        assertFalse(validator.isValid(input, context), description + " should be invalid");
    }

    static Stream<Object[]> provideMaliciousInputs() {
        return Stream.of(
            new Object[]{"SQL Injection - DROP TABLE", "'; DROP TABLE blog_posts;--"},
            new Object[]{"SQL Injection - OR 1=1", "' OR '1'='1"},
            new Object[]{"SQL Injection - UNION SELECT", "' UNION SELECT * FROM users--"},
            new Object[]{"XSS - Script tag", "<script>alert('xss')</script>"},
            new Object[]{"XSS - Script tag with spaces", "< script >alert('xss')</script>"},
            new Object[]{"XSS - Img onerror", "<img src=x onerror=alert(1)>"},
            new Object[]{"XSS - JavaScript protocol", "javascript:alert(1)"},
            new Object[]{"XSS - Iframe", "<iframe src='evil.com'>"},
            new Object[]{"XSS - Object tag", "<object data='evil.com'>"},
            new Object[]{"Path Traversal - Basic", "../../../etc/passwd"},
            new Object[]{"Path Traversal - Encoded", "%2e%2e%2f%2e%2e%2fetc/passwd"}
        );
    }

    @ParameterizedTest
    @MethodSource("provideValidInputs")
    @DisplayName("Valid inputs should be valid: {0}")
    void validInputsShouldBeValid(String description, String input) {
        assertTrue(validator.isValid(input, context), description + " should be valid");
    }

    static Stream<Object[]> provideValidInputs() {
        return Stream.of(
            new Object[]{"Normal title", "Como fazer artesanato em casa"},
            new Object[]{"Title with question mark", "O que você precisa saber sobre X?"},
            new Object[]{"Title with exclamation", "Incrível! Novidades chegaram!"},
            new Object[]{"Title with numbers", "Top 10 dicas de decoração"},
            new Object[]{"Title with special chars", "Guia completo: passo-a-passo (atualizado)"},
            new Object[]{"Title with accents", "Solução para decoração: como aplicar"},
            new Object[]{"Title with quotes", "Dicas do \"artesão\" especialista"},
            new Object[]{"Long title", "Como criar peças incríveis com materiais reciclados e sustentáveis - Guia completo 2024"}
        );
    }
}

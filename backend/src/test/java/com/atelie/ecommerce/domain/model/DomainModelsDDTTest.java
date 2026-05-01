package com.atelie.ecommerce.domain.model;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import com.atelie.ecommerce.domain.common.validation.SecurityValidator;
import com.atelie.ecommerce.domain.exception.InvalidEntityException;
import com.atelie.ecommerce.domain.provider.RouteContext;
import com.atelie.ecommerce.domain.provider.RuleMatch;
import com.atelie.ecommerce.domain.provider.RuleMatcher;

@SpringBootTest
@ActiveProfiles("test")
class DomainModelsDDTTest {

    @Autowired
    private SecurityValidator securityValidator;

    @Autowired
    private RuleMatcher ruleMatcher;

    @Nested
    @DisplayName("SecurityValidator Tests")
    class SecurityValidatorTests {

        @Test
        void securityValidator_Injection_Test_SQL_Detected() {
            String maliciousInput = "test' OR 1=1--";
            assertThrows(InvalidEntityException.class, () ->
                securityValidator.validateField("testField", maliciousInput, false, true, false));
        }

        @Test
        void securityValidator_Injection_Test_XSS_Detected() {
            String maliciousInput = "<script>alert('xss')</script>";
            assertThrows(InvalidEntityException.class, () ->
                securityValidator.validateField("testField", maliciousInput, false, false, false));
        }

        @Test
        void securityValidator_Injection_Test_PathTraversal_Detected() {
            String maliciousInput = "../../etc/passwd";
            assertThrows(InvalidEntityException.class, () ->
                securityValidator.validateField("testField", maliciousInput, false, false, true));
        }

        @Test
        void securityValidator_ValidInput_NoException() {
            String validInput = "Valid product name";
            assertDoesNotThrow(() ->
                securityValidator.validateField("name", validInput, false, true, true));
        }

        @Test
        void securityValidator_NullValue_NoException() {
            assertDoesNotThrow(() ->
                securityValidator.validateField("name", null, false, true, true));
        }

        @Test
        void securityValidator_EmptyValue_NoException() {
            assertDoesNotThrow(() ->
                securityValidator.validateField("name", "", false, true, true));
        }

        @Test
        void securityValidator_WhiteSpaceValue_NoException() {
            String whitespace = "   ";
            assertDoesNotThrow(() ->
                securityValidator.validateField("name", whitespace, false, true, true));
        }

        @Test
        void securityValidator_AllowXSS_NoException() {
            String inputWithScript = "<script>alert('test')</script>";
            assertDoesNotThrow(() ->
                securityValidator.validateField("testField", inputWithScript, true, false, false));
        }

        @Test
        void securityValidator_SanitizeHtml_RemovesScriptTags() {
            String input = "<script>alert('xss')</script><p>Safe text</p>";
            String result = securityValidator.sanitizeHtml(input);
            assertFalse(result.contains("<script>"));
            assertTrue(result.contains("<p>"));
        }

        @Test
        void securityValidator_SanitizeHtml_PreservesBasicTags() {
            String input = "<b>Bold</b><i>Italic</i><a href='http://example.com'>Link</a>";
            String result = securityValidator.sanitizeHtml(input);
            assertTrue(result.contains("<b>"));
            assertTrue(result.contains("<i>"));
        }

        @Test
        void securityValidator_SanitizeHtml_NullInput() {
            String result = securityValidator.sanitizeHtml(null);
            assertNull(result);
        }

        @ParameterizedTest
        @MethodSource("provideSecurityValidationScenarios")
        void securityValidator_ValidationScenarios(String description, String fieldName, 
                String value, boolean allowXss, boolean checkSql, boolean checkPath,
                Class<? extends Exception> expectedException) {
            if (expectedException != null) {
                assertThrows(expectedException, () ->
                    securityValidator.validateField(fieldName, value, allowXss, checkSql, checkPath));
            } else {
                assertDoesNotThrow(() ->
                    securityValidator.validateField(fieldName, value, allowXss, checkSql, checkPath));
            }
        }

        static Stream<Object[]> provideSecurityValidationScenarios() {
            return Stream.of(
                new Object[]{"T01: [CF] Valid text", "field", "Valid text", false, true, true, null},
                new Object[]{"T02: [SI] SQL injection UNION", "field", "test UNION SELECT", false, true, false, InvalidEntityException.class},
                new Object[]{"T03: [SI] SQL injection OR", "field", "a OR 1=1", false, true, false, InvalidEntityException.class},
                new Object[]{"T04: [SI] XSS script tag", "field", "<script>", false, false, false, InvalidEntityException.class},
                new Object[]{"T05: [SI] XSS javascript", "field", "javascript:alert()", false, false, false, InvalidEntityException.class},
                new Object[]{"T06: [SI] Path traversal ../", "field", "../etc/passwd", false, false, true, InvalidEntityException.class},
                new Object[]{"T07: [SI] Path traversal encoded", "field", "%2e%2e%2f", false, false, true, InvalidEntityException.class},
                new Object[]{"T08: [BC] Empty string passes", "field", "", false, true, true, null},
                new Object[]{"T09: [BC] Null passes", "field", null, false, true, true, null},
                new Object[]{"T10: [CF] Allow XSS passes", "field", "<script>", true, false, false, null}
            );
        }
    }

    @Nested
    @DisplayName("RuleMatcher Tests")
    class RuleMatcherTests {

        @Test
        void ruleMatcher_NullContext_ReturnsFalse() {
            String rule = "{\"country\": \"BR\"}";
            RuleMatch result = ruleMatcher.matches(null, rule);
            assertFalse(result.matched());
        }

        @Test
        void ruleMatcher_NullRule_ReturnsFalse() {
            RouteContext context = new RouteContext("BR", "12345", new BigDecimal("100"), null);
            RuleMatch result = ruleMatcher.matches(context, null);
            assertFalse(result.matched());
        }

        @Test
        void ruleMatcher_EmptyRule_ReturnsFalse() {
            RouteContext context = new RouteContext("BR", "12345", new BigDecimal("100"), null);
            RuleMatch result = ruleMatcher.matches(context, "");
            assertFalse(result.matched());
        }

        @Test
        void ruleMatcher_CountryMatch_ReturnsTrue() {
            RouteContext context = new RouteContext("BR", "12345", new BigDecimal("100"), null);
            String rule = "{\"country\": \"BR\"}";
            RuleMatch result = ruleMatcher.matches(context, rule);
            assertTrue(result.matched());
        }

        @Test
        void ruleMatcher_CountryMismatch_ReturnsFalse() {
            RouteContext context = new RouteContext("US", "12345", new BigDecimal("100"), null);
            String rule = "{\"country\": \"BR\"}";
            RuleMatch result = ruleMatcher.matches(context, rule);
            assertFalse(result.matched());
        }

        @Test
        void ruleMatcher_CepPrefixMatch_ReturnsTrue() {
            RouteContext context = new RouteContext("BR", "12345678", new BigDecimal("100"), null);
            String rule = "{\"cep_prefix\": [\"123\"]}";
            RuleMatch result = ruleMatcher.matches(context, rule);
            assertTrue(result.matched());
        }

        @Test
        void ruleMatcher_CepPrefixMismatch_ReturnsFalse() {
            RouteContext context = new RouteContext("BR", "98765432", new BigDecimal("100"), null);
            String rule = "{\"cep_prefix\": [\"123\"]}";
            RuleMatch result = ruleMatcher.matches(context, rule);
            assertFalse(result.matched());
        }

        @Test
        void ruleMatcher_MinTotalMatch_ReturnsTrue() {
            RouteContext context = new RouteContext("BR", "12345", new BigDecimal("150"), null);
            String rule = "{\"min_total\": 100}";
            RuleMatch result = ruleMatcher.matches(context, rule);
            assertTrue(result.matched());
        }

        @Test
        void ruleMatcher_MinTotalMismatch_ReturnsFalse() {
            RouteContext context = new RouteContext("BR", "12345", new BigDecimal("50"), null);
            String rule = "{\"min_total\": 100}";
            RuleMatch result = ruleMatcher.matches(context, rule);
            assertFalse(result.matched());
        }

        @Test
        void ruleMatcher_InvalidJson_ReturnsFalse() {
            RouteContext context = new RouteContext("BR", "12345", new BigDecimal("100"), null);
            String rule = "{\"invalid\":}";
            RuleMatch result = ruleMatcher.matches(context, rule);
            assertFalse(result.matched());
        }

        @Test
        void ruleMatcher_SpELExpression_Matches() {
            RouteContext context = new RouteContext("BR", "12345", new BigDecimal("150"), null);
            String rule = "{\"expression\": \"#ctx.country() == 'BR'\"}";
            RuleMatch result = ruleMatcher.matches(context, rule);
            assertTrue(result.matched());
        }

        @Test
        void ruleMatcher_SpELExpression_NoMatch() {
            RouteContext context = new RouteContext("US", "12345", new BigDecimal("150"), null);
            String rule = "{\"expression\": \"#ctx.country() == 'BR'\"}";
            RuleMatch result = ruleMatcher.matches(context, rule);
            assertFalse(result.matched());
        }

        @ParameterizedTest
        @MethodSource("provideRuleMatcherScenarios")
        void ruleMatcher_MatchingScenarios(String description, RouteContext context, 
                String rule, boolean expectedMatch) {
            RuleMatch result = ruleMatcher.matches(context, rule);
            assertEquals(expectedMatch, result.matched());
        }

        static Stream<Object[]> provideRuleMatcherScenarios() {
            return Stream.of(
                new Object[]{new RouteContext("BR", "12345", new BigDecimal("100"), null), 
                    "{\"country\": \"BR\"}", true},
                new Object[]{new RouteContext("US", "12345", new BigDecimal("100"), null), 
                    "{\"country\": \"BR\"}", false},
                new Object[]{new RouteContext("BR", "12345678", new BigDecimal("100"), null), 
                    "{\"cep_prefix\": [\"123\"]}", true},
                new Object[]{new RouteContext("BR", "98765432", new BigDecimal("100"), null), 
                    "{\"cep_prefix\": [\"123\"]}", false},
                new Object[]{new RouteContext("BR", "12345", new BigDecimal("150"), null), 
                    "{\"min_total\": 100}", true},
                new Object[]{new RouteContext("BR", "12345", new BigDecimal("50"), null), 
                    "{\"min_total\": 100}", false},
                new Object[]{new RouteContext("BR", "12345", new BigDecimal("100"), null), 
                    "{\"expression\": \"#ctx.country() == 'BR'\"}", true},
                new Object[]{new RouteContext("US", "12345", new BigDecimal("100"), null), 
                    "{\"expression\": \"#ctx.country() == 'BR'\"}", false},
                new Object[]{new RouteContext("BR", "12345", new BigDecimal("200"), null), 
                    "{\"expression\": \"#ctx.cartTotal() > 100\", \"country\": \"BR\"}", true},
                new Object[]{null, "{\"country\": \"BR\"}", false},
                new Object[]{new RouteContext("BR", "12345", new BigDecimal("100"), null), null, false},
                new Object[]{new RouteContext("BR", "12345", new BigDecimal("100"), null), "", false}
            );
        }
    }

    @Nested
    @DisplayName("RuleMatch Record Tests")
    class RuleMatchTests {

        @Test
        void ruleMatch_Constructor_SetsValues() {
            RuleMatch match = new RuleMatch(true, "test_reason");
            assertTrue(match.matched());
            assertEquals("test_reason", match.reason());
        }

        @Test
        void ruleMatch_FalseMatch() {
            RuleMatch match = new RuleMatch(false, "mismatch");
            assertFalse(match.matched());
            assertEquals("mismatch", match.reason());
        }
    }
}

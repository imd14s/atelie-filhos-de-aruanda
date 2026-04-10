package com.atelie.ecommerce.infrastructure.security;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;

import static org.junit.jupiter.api.Assertions.*;

/**
 * DDT Tests for InputSanitizer
 * 
 * Follows the Data-Driven Testing pattern with comprehensive coverage of:
 * - Happy path scenarios
 * - Boundary conditions
 * - Security attack vectors (XSS, SQL Injection)
 * - Error handling
 * 
 * @author Atelie Security Team
 * @version 1.0
 */
@DisplayName("InputSanitizer DDT Tests")
class InputSanitizerDDTTest {

    // ========================================
    // XSS Attack Prevention Tests
    // ========================================
    
    @Nested
    @DisplayName("XSS Attack Prevention")
    class XSSPreventionTests {

        @Test
        @DisplayName("Should detect and reject script tags")
        void shouldDetectScriptTags() {
            String maliciousInput = "<script>alert('XSS')</script>";
            assertThrows(IllegalArgumentException.class, () -> {
                InputSanitizer.sanitize(maliciousInput);
            });
        }

        @Test
        @DisplayName("Should detect and reject event handlers")
        void shouldDetectEventHandlers() {
            String[] maliciousInputs = {
                "<img src=x onerror=alert(1)>",
                "<body onload=alert(1)>",
                "<div onclick=alert(1)>",
                "javascript:alert(1)"
            };

            for (String input : maliciousInputs) {
                assertThrows(IllegalArgumentException.class, () -> {
                    InputSanitizer.sanitize(input);
                }, "Failed to detect XSS in: " + input);
            }
        }

        @Test
        @DisplayName("Should detect dangerous HTML tags")
        void shouldDetectDangerousTags() {
            String[] dangerousTags = {
                "<iframe src='evil.com'></iframe>",
                "<object data='evil.swf'></object>",
                "<embed src='evil.swf'>",
                "<form action='evil.com'></form>"
            };

            for (String tag : dangerousTags) {
                assertThrows(IllegalArgumentException.class, () -> {
                    InputSanitizer.sanitize(tag);
                }, "Failed to detect dangerous tag: " + tag);
            }
        }
    }

    // ========================================
    // SQL Injection Prevention Tests
    // ========================================
    
    @Nested
    @DisplayName("SQL Injection Prevention")
    class SQLInjectionPreventionTests {

        @Test
        @DisplayName("Should detect DROP TABLE attempts")
        void shouldDetectDropTable() {
            String[] maliciousInputs = {
                "'; DROP TABLE users;--",
                "DROP TABLE users",
                "drop table users",
                "DROP DATABASE ecommerce"
            };

            for (String input : maliciousInputs) {
                assertThrows(IllegalArgumentException.class, () -> {
                    InputSanitizer.sanitize(input);
                }, "Failed to detect DROP attack: " + input);
            }
        }

        @Test
        @DisplayName("Should detect UNION SELECT attempts")
        void shouldDetectUnionSelect() {
            String[] maliciousInputs = {
                "' UNION SELECT * FROM users--",
                "1 UNION SELECT password FROM users",
                "UNION ALL SELECT credit_card FROM orders"
            };

            for (String input : maliciousInputs) {
                assertThrows(IllegalArgumentException.class, () -> {
                    InputSanitizer.sanitize(input);
                }, "Failed to detect UNION attack: " + input);
            }
        }

        @Test
        @DisplayName("Should detect SQL comment patterns")
        void shouldDetectSqlComments() {
            String[] maliciousInputs = {
                "admin'--",
                "password'#",
                "value /* malicious */"
            };

            for (String input : maliciousInputs) {
                assertTrue(InputSanitizer.containsSQLInjection(input), 
                    "Failed to detect SQL comment: " + input);
            }
        }

        @Test
        @DisplayName("Should detect always-true conditions")
        void shouldDetectAlwaysTrueConditions() {
            String[] maliciousInputs = {
                "' OR '1'='1",
                "' OR 1=1--",
                "admin' AND 1=1--"
            };

            for (String input : maliciousInputs) {
                assertTrue(InputSanitizer.containsSQLInjection(input),
                    "Failed to detect always-true condition: " + input);
            }
        }
    }

    // ========================================
    // HTML Escaping Tests
    // ========================================
    
    @Nested
    @DisplayName("HTML Escaping")
    class HTMLEscapingTests {

        @Test
        @DisplayName("Should escape basic HTML characters")
        void shouldEscapeBasicHTML() {
            assertEquals("&lt;script&gt;", InputSanitizer.escapeHtml("<script>"));
            assertEquals("&lt;", InputSanitizer.escapeHtml("<"));
        }

        @Test
        @DisplayName("Should escape quotes properly")
        void shouldEscapeQuotes() {
            assertEquals("&quot;test&quot;", InputSanitizer.escapeHtml("\"test\""));
            assertEquals("&#x27;test&#x27;", InputSanitizer.escapeHtml("'test'"));
        }

        @Test
        @DisplayName("Should handle empty and null inputs")
        void shouldHandleEmptyAndNull() {
            assertEquals("", InputSanitizer.escapeHtml(""));
            assertEquals(null, InputSanitizer.escapeHtml(null));
        }
    }

    // ========================================
    // Email Sanitization Tests
    // ========================================
    
    @Nested
    @DisplayName("Email Sanitization")
    class EmailSanitizationTests {

        @Test
        @DisplayName("Should accept valid emails")
        void shouldAcceptValidEmails() {
            String[] validEmails = {
                "user@example.com",
                "user.name@example.com",
                "user+tag@example.co.uk",
                "user123@test.org"
            };

            for (String email : validEmails) {
                assertDoesNotThrow(() -> {
                    InputSanitizer.sanitizeEmail(email);
                }, "Should accept valid email: " + email);
            }
        }

        @Test
        @DisplayName("Should reject invalid emails")
        void shouldRejectInvalidEmails() {
            String[] invalidEmails = {
                "",
                "   ",
                "invalid",
                "@example.com",
                "user@",
                "user@invalid",
                "<script>@evil.com"
            };

            for (String email : invalidEmails) {
                assertThrows(IllegalArgumentException.class, () -> {
                    InputSanitizer.sanitizeEmail(email);
                }, "Should reject invalid email: " + email);
            }
        }
    }

    // ========================================
    // Name Sanitization Tests
    // ========================================
    
    @Nested
    @DisplayName("Name Sanitization")
    class NameSanitizationTests {

        @Test
        @DisplayName("Should accept valid names")
        void shouldAcceptValidNames() {
            String[] validNames = {
                "João Silva",
                "Maria Santos",
                "John O'Brien",
                "Mary-Jane Watson",
                "José María"
            };

            for (String name : validNames) {
                assertDoesNotThrow(() -> {
                    InputSanitizer.sanitizeName(name, "Name", 2, 100);
                }, "Should accept valid name: " + name);
            }
        }

        @Test
        @DisplayName("Should reject names with XSS")
        void shouldRejectNamesWithXSS() {
            String[] maliciousNames = {
                "<script>alert(1)</script>",
                "John <img src=x onerror=alert(1)>",
                "Name <iframe src='evil.com'>"
            };

            for (String name : maliciousNames) {
                assertThrows(IllegalArgumentException.class, () -> {
                    InputSanitizer.sanitizeName(name, "Name", 2, 100);
                }, "Should reject name with XSS: " + name);
            }
        }

        @Test
        @DisplayName("Should validate name length")
        void shouldValidateNameLength() {
            // Too short
            assertThrows(IllegalArgumentException.class, () -> {
                InputSanitizer.sanitizeName("A", "Name", 2, 100);
            });

            // Too long
            assertThrows(IllegalArgumentException.class, () -> {
                InputSanitizer.sanitizeName("A".repeat(101), "Name", 2, 100);
            });

            // Valid boundary
            assertDoesNotThrow(() -> {
                InputSanitizer.sanitizeName("AB", "Name", 2, 100);
                InputSanitizer.sanitizeName("A".repeat(100), "Name", 2, 100);
            });
        }
    }

    // ========================================
    // Number Sanitization Tests
    // ========================================
    
    @Nested
    @DisplayName("Number Sanitization")
    class NumberSanitizationTests {

        @Test
        @DisplayName("Should accept valid numbers in range")
        void shouldAcceptValidNumbers() {
            assertDoesNotThrow(() -> {
                InputSanitizer.sanitizeNumber(50.0, "Discount", 0.0, 100.0);
                InputSanitizer.sanitizeNumber(0.0, "Discount", 0.0, 100.0);
                InputSanitizer.sanitizeNumber(100.0, "Discount", 0.0, 100.0);
            });
        }

        @Test
        @DisplayName("Should reject numbers out of range")
        void shouldRejectOutOfRangeNumbers() {
            assertThrows(IllegalArgumentException.class, () -> {
                InputSanitizer.sanitizeNumber(-1.0, "Discount", 0.0, 100.0);
            });

            assertThrows(IllegalArgumentException.class, () -> {
                InputSanitizer.sanitizeNumber(101.0, "Discount", 0.0, 100.0);
            });

            assertThrows(IllegalArgumentException.class, () -> {
                InputSanitizer.sanitizeNumber(null, "Discount", 0.0, 100.0);
            });
        }
    }

    // ========================================
    // Edge Cases and Boundary Tests
    // ========================================
    
    @Nested
    @DisplayName("Edge Cases and Boundaries")
    class EdgeCasesTests {

        @Test
        @DisplayName("Should handle null and empty inputs")
        void shouldHandleNullAndEmpty() {
            assertEquals("", InputSanitizer.sanitize(null));
            assertEquals("", InputSanitizer.sanitize(""));
            assertEquals("", InputSanitizer.sanitize("   "));
        }

        @Test
        @DisplayName("Should handle unicode characters")
        void shouldHandleUnicode() {
            String validUnicode = "Olá! こんにちは";
            assertDoesNotThrow(() -> {
                InputSanitizer.sanitize(validUnicode);
            });
        }

        @Test
        @DisplayName("Should handle very long inputs")
        void shouldHandleLongInputs() {
            String longInput = "A".repeat(10000);
            assertDoesNotThrow(() -> {
                InputSanitizer.sanitize(longInput);
            });
        }

        @Test
        @DisplayName("Should preserve safe special characters")
        void shouldPreserveSafeSpecialChars() {
            String safeInput = "Hello, World! How are you? I'm fine - thanks.";
            assertDoesNotThrow(() -> {
                String result = InputSanitizer.sanitize(safeInput);
                assertTrue(result.contains("Hello"));
            });
        }
    }
}

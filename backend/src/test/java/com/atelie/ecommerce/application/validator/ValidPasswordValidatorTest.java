package com.atelie.ecommerce.application.validator;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ValidPasswordValidatorTest {

    @Test
    void testValidPassword_withMinLength() {
        ValidPasswordValidator validator = new ValidPasswordValidator();
        ValidPassword annotation = createMockAnnotation(6, false, false, false, false);
        validator.initialize(annotation);
        
        assertTrue(validator.isValid("senha1", null));
        assertTrue(validator.isValid("123456", null));
    }

    @Test
    void testInvalidPassword_tooShort() {
        ValidPasswordValidator validator = new ValidPasswordValidator();
        ValidPassword annotation = createMockAnnotation(6, false, false, false, false);
        validator.initialize(annotation);
        
        assertFalse(validator.isValid("12345", null));
    }

    @Test
    void testValidPassword_withDigit() {
        ValidPasswordValidator validator = new ValidPasswordValidator();
        ValidPassword annotation = createMockAnnotation(6, false, false, true, false);
        validator.initialize(annotation);
        
        assertTrue(validator.isValid("senha1", null));
        assertTrue(validator.isValid("abc123", null));
    }

    @Test
    void testInvalidPassword_withoutDigit() {
        ValidPasswordValidator validator = new ValidPasswordValidator();
        ValidPassword annotation = createMockAnnotation(6, false, false, true, false);
        validator.initialize(annotation);
        
        assertFalse(validator.isValid("senha", null));
    }

    @Test
    void testValidPassword_withUppercase() {
        ValidPasswordValidator validator = new ValidPasswordValidator();
        ValidPassword annotation = createMockAnnotation(6, true, false, false, false);
        validator.initialize(annotation);
        
        assertTrue(validator.isValid("Senha1", null));
        assertTrue(validator.isValid("ABC123", null));
    }

    @Test
    void testInvalidPassword_withoutUppercase() {
        ValidPasswordValidator validator = new ValidPasswordValidator();
        ValidPassword annotation = createMockAnnotation(6, true, false, false, false);
        validator.initialize(annotation);
        
        assertFalse(validator.isValid("senha1", null));
    }

    @Test
    void testValidPassword_withLowercase() {
        ValidPasswordValidator validator = new ValidPasswordValidator();
        ValidPassword annotation = createMockAnnotation(6, false, true, false, false);
        validator.initialize(annotation);
        
        assertTrue(validator.isValid("senha1", null));
        assertTrue(validator.isValid("abc123", null));
    }

    @Test
    void testInvalidPassword_withoutLowercase() {
        ValidPasswordValidator validator = new ValidPasswordValidator();
        ValidPassword annotation = createMockAnnotation(6, false, true, false, false);
        validator.initialize(annotation);
        
        assertFalse(validator.isValid("SENHA1", null));
    }

    @Test
    void testValidPassword_withSpecialChar() {
        ValidPasswordValidator validator = new ValidPasswordValidator();
        ValidPassword annotation = createMockAnnotation(6, false, false, false, true);
        validator.initialize(annotation);
        
        assertTrue(validator.isValid("senh@1", null));
        assertTrue(validator.isValid("abc!@#", null));
    }

    @Test
    void testInvalidPassword_withoutSpecialChar() {
        ValidPasswordValidator validator = new ValidPasswordValidator();
        ValidPassword annotation = createMockAnnotation(6, false, false, false, true);
        validator.initialize(annotation);
        
        assertFalse(validator.isValid("senha1", null));
    }

    @Test
    void testNullPassword() {
        ValidPasswordValidator validator = new ValidPasswordValidator();
        ValidPassword annotation = createMockAnnotation(6, false, false, false, false);
        validator.initialize(annotation);
        
        assertTrue(validator.isValid(null, null));
    }

    @Test
    void testBlankPassword() {
        ValidPasswordValidator validator = new ValidPasswordValidator();
        ValidPassword annotation = createMockAnnotation(6, false, false, false, false);
        validator.initialize(annotation);
        
        assertTrue(validator.isValid("", null));
    }

    private ValidPassword createMockAnnotation(int minLength, boolean requireUppercase, 
                                               boolean requireLowercase, boolean requireDigit, 
                                               boolean requireSpecial) {
        return new ValidPassword() {
            public int minLength() { return minLength; }
            public boolean requireUppercase() { return requireUppercase; }
            public boolean requireLowercase() { return requireLowercase; }
            public boolean requireDigit() { return requireDigit; }
            public boolean requireSpecial() { return requireSpecial; }
            public String message() { return "Senha inválida"; }
            public Class<?>[] groups() { return new Class[0]; }
            public Class<? extends jakarta.validation.Payload>[] payload() { return new Class[0]; }
            @Override
            public Class<? extends java.lang.annotation.Annotation> annotationType() {
                return ValidPassword.class;
            }
        };
    }
}

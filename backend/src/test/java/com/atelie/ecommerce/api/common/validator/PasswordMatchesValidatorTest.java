package com.atelie.ecommerce.application.validator;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PasswordMatchesValidatorTest {

    @Test
    void testValidPasswordMatch() {
        PasswordMatchesValidator validator = new PasswordMatchesValidator();
        PasswordMatches annotation = createMockAnnotation();
        validator.initialize(annotation);
        
        jakarta.validation.ConstraintValidatorContext context = org.mockito.Mockito.mock(jakarta.validation.ConstraintValidatorContext.class);
        TestDto dto = new TestDto("senha123", "senha123");
        assertTrue(validator.isValid(dto, context));
    }

    @Test
    void testInvalidPasswordMatch() {
        PasswordMatchesValidator validator = new PasswordMatchesValidator();
        PasswordMatches annotation = createMockAnnotation();
        validator.initialize(annotation);
        
        jakarta.validation.ConstraintValidatorContext context = org.mockito.Mockito.mock(jakarta.validation.ConstraintValidatorContext.class);
        jakarta.validation.ConstraintValidatorContext.ConstraintViolationBuilder builder = org.mockito.Mockito.mock(jakarta.validation.ConstraintValidatorContext.ConstraintViolationBuilder.class);
        jakarta.validation.ConstraintValidatorContext.ConstraintViolationBuilder.NodeBuilderCustomizableContext nodeBuilder = org.mockito.Mockito.mock(jakarta.validation.ConstraintValidatorContext.ConstraintViolationBuilder.NodeBuilderCustomizableContext.class);
        
        org.mockito.Mockito.when(context.buildConstraintViolationWithTemplate(org.mockito.ArgumentMatchers.anyString())).thenReturn(builder);
        org.mockito.Mockito.when(builder.addPropertyNode(org.mockito.ArgumentMatchers.anyString())).thenReturn(nodeBuilder);
        
        TestDto dto = new TestDto("senha123", "senha456");
        assertFalse(validator.isValid(dto, context));
    }

    @Test
    void testNullPasswords() {
        PasswordMatchesValidator validator = new PasswordMatchesValidator();
        PasswordMatches annotation = createMockAnnotation();
        validator.initialize(annotation);
        
        jakarta.validation.ConstraintValidatorContext context = org.mockito.Mockito.mock(jakarta.validation.ConstraintValidatorContext.class);
        TestDto dto = new TestDto(null, null);
        assertTrue(validator.isValid(dto, context));
    }

    @Test
    void testEmptyPasswords() {
        PasswordMatchesValidator validator = new PasswordMatchesValidator();
        PasswordMatches annotation = createMockAnnotation();
        validator.initialize(annotation);
        
        jakarta.validation.ConstraintValidatorContext context = org.mockito.Mockito.mock(jakarta.validation.ConstraintValidatorContext.class);
        TestDto dto = new TestDto("", "");
        assertTrue(validator.isValid(dto, context));
    }

    private PasswordMatches createMockAnnotation() {
        return new PasswordMatches() {
            public String message() { return "As senhas não coincidem"; }
            public Class<?>[] groups() { return new Class[0]; }
            public Class<? extends jakarta.validation.Payload>[] payload() { return new Class[0]; }
            public String passwordField() { return "password"; }
            public String confirmPasswordField() { return "confirmPassword"; }
            @Override
            public Class<? extends java.lang.annotation.Annotation> annotationType() {
                return PasswordMatches.class;
            }
        };
    }

    static class TestDto {
        private String password;
        private String confirmPassword;

        TestDto(String password, String confirmPassword) {
            this.password = password;
            this.confirmPassword = confirmPassword;
        }

        public String getPassword() { return password; }
        public String getConfirmPassword() { return confirmPassword; }
    }
}

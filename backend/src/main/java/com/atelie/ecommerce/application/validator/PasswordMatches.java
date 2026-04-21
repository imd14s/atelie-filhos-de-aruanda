package com.atelie.ecommerce.application.validator;

import java.lang.annotation.*;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

/**
 * Validação de senha com confirmação
 * Usado para verificar se password e confirmPassword são iguais
 */
@Documented
@Constraint(validatedBy = PasswordMatchesValidator.class)
@Target({ElementType.TYPE, ElementType.FIELD})
@Retention(RetentionPolicy.RUNTIME)
public @interface PasswordMatches {
    String message() default "As senhas não coincidem";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
    
    String passwordField() default "password";
    String confirmPasswordField() default "confirmPassword";
}

package com.atelie.ecommerce.application.validator;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

@Documented
@Constraint(validatedBy = ValidPasswordValidator.class)
@Target({ElementType.FIELD})
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidPassword {
    int minLength() default 6;
    boolean requireUppercase() default false;
    boolean requireLowercase() default false;
    boolean requireDigit() default false;
    boolean requireSpecial() default false;
    String message() default "Senha inválida";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
package com.atelie.ecommerce.application.validator;

import java.lang.annotation.*;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

@Documented
@Constraint(validatedBy = NoMaliciousContentValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface NoMaliciousContent {
    String message() default "Conteúdo malicioso detectado no campo";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}

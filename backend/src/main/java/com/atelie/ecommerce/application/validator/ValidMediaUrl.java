package com.atelie.ecommerce.application.validator;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

@Documented
@Constraint(validatedBy = ValidMediaUrlValidator.class)
@Target({ElementType.FIELD})
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidMediaUrl {
    String message() default "URL de mídia inválida. Use apenas URLs do Cloudinary ou Google Avatar.";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
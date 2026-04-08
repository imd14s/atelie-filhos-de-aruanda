package com.atelie.ecommerce.application.validator;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.lang.reflect.Field;

/**
 * Validador que verifica se password e confirmPassword são iguais
 */
import org.springframework.stereotype.Component;

@Component
public class PasswordMatchesValidator implements ConstraintValidator<PasswordMatches, Object> {

    private String passwordField;
    private String confirmPasswordField;

    @Override
    public void initialize(PasswordMatches constraintAnnotation) {
        this.passwordField = constraintAnnotation.passwordField();
        this.confirmPasswordField = constraintAnnotation.confirmPasswordField();
    }

    @Override
    public boolean isValid(Object obj, ConstraintValidatorContext context) {
        try {
            Field passwordFieldObj = obj.getClass().getDeclaredField(passwordField);
            Field confirmPasswordFieldObj = obj.getClass().getDeclaredField(confirmPasswordField);
            
            passwordFieldObj.setAccessible(true);
            confirmPasswordFieldObj.setAccessible(true);
            
            String password = (String) passwordFieldObj.get(obj);
            String confirmPassword = (String) confirmPasswordFieldObj.get(obj);
            
            // Se ambos forem null ou vazios, considera válido (validação de required é outra)
            if ((password == null || password.isEmpty()) && 
                (confirmPassword == null || confirmPassword.isEmpty())) {
                return true;
            }
            
            boolean matches = password != null && password.equals(confirmPassword);
            
            if (!matches) {
                context.disableDefaultConstraintViolation();
                context.buildConstraintViolationWithTemplate("As senhas não coincidem")
                    .addPropertyNode(confirmPasswordField)
                    .addConstraintViolation();
            }
            
            return matches;
        } catch (NoSuchFieldException | IllegalAccessException e) {
            return false;
        }
    }
}

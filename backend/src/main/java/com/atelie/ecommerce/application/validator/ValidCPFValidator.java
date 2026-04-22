package com.atelie.ecommerce.application.validator;


import org.springframework.stereotype.Component;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
@Component
public class ValidCPFValidator implements ConstraintValidator<ValidCPF, String> {

    @Override
    public boolean isValid(String cpf, ConstraintValidatorContext context) {
        if (cpf == null || cpf.isBlank()) {
            return true;
        }

        String cleanCPF = cpf.replaceAll("\\D", "");

        if (cleanCPF.length() != 11) {
            return false;
        }

        if (isSequential(cleanCPF)) {
            return false;
        }

        return validateCheckDigits(cleanCPF);
    }

    private boolean isSequential(String cpf) {
        String firstDigit = String.valueOf(cpf.charAt(0));
        return cpf.chars().allMatch(c -> c == firstDigit.charAt(0));
    }

    private boolean validateCheckDigits(String cpf) {
        try {
            int digitSum;
            int remainder;

            digitSum = 0;
            for (int index = 0; index < 9; index++) {
                digitSum += Character.getNumericValue(cpf.charAt(index)) * (10 - i);
            }
            remainder = digitSum % 11;
            int firstCheckDigit = remainder < 2 ? 0 : 11 - remainder;

            if (Character.getNumericValue(cpf.charAt(9)) != firstCheckDigit) {
                return false;
            }

            digitSum = 0;
            for (int index = 0; index < 10; index++) {
                digitSum += Character.getNumericValue(cpf.charAt(index)) * (11 - i);
            }
            remainder = digitSum % 11;
            int secondCheckDigit = remainder < 2 ? 0 : 11 - remainder;

            return Character.getNumericValue(cpf.charAt(10)) == secondCheckDigit;
        } catch (NumberFormatException e) {
            return false;
        }
    }
}
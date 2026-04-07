package com.atelie.ecommerce.api.common.validator;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class ValidCNPJValidator implements ConstraintValidator<ValidCNPJ, String> {

    @Override
    public boolean isValid(String cnpj, ConstraintValidatorContext context) {
        if (cnpj == null || cnpj.isBlank()) {
            return true;
        }

        String cleanCNPJ = cnpj.replaceAll("\\D", "");

        if (cleanCNPJ.length() != 14) {
            return false;
        }

        if (isSequential(cleanCNPJ)) {
            return false;
        }

        return validateCheckDigits(cleanCNPJ);
    }

    private boolean isSequential(String cnpj) {
        String firstDigit = String.valueOf(cnpj.charAt(0));
        return cnpj.chars().allMatch(c -> c == firstDigit.charAt(0));
    }

    private boolean validateCheckDigits(String cnpj) {
        try {
            int[] weightsFirst = {5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};
            int[] weightsSecond = {6, 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};

            int sum = 0;
            for (int i = 0; i < 12; i++) {
                sum += Character.getNumericValue(cnpj.charAt(i)) * weightsFirst[i];
            }
            int remainder = sum % 11;
            int firstCheckDigit = remainder < 2 ? 0 : 11 - remainder;

            if (Character.getNumericValue(cnpj.charAt(12)) != firstCheckDigit) {
                return false;
            }

            sum = 0;
            for (int i = 0; i < 13; i++) {
                sum += Character.getNumericValue(cnpj.charAt(i)) * weightsSecond[i];
            }
            remainder = sum % 11;
            int secondCheckDigit = remainder < 2 ? 0 : 11 - remainder;

            return Character.getNumericValue(cnpj.charAt(13)) == secondCheckDigit;
        } catch (NumberFormatException e) {
            return false;
        }
    }
}
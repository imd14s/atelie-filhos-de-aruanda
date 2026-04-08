package com.atelie.ecommerce.application.validator;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import org.springframework.stereotype.Component;

@Component
public class ValidDocumentValidator implements ConstraintValidator<ValidDocument, String> {

    private ValidDocument.DocumentType type;

    @Override
    public void initialize(ValidDocument constraintAnnotation) {
        this.type = constraintAnnotation.type();
    }

    @Override
    public boolean isValid(String document, ConstraintValidatorContext context) {
        if (document == null || document.isBlank()) {
            return true;
        }

        if (type == ValidDocument.DocumentType.CPF) {
            String cleanCPF = document.replaceAll("\\D", "");
            return validateCPF(cleanCPF);
        } else if (type == ValidDocument.DocumentType.CNPJ) {
            // Novo CNPJ Alfanumérico (2026): permite letras na Raiz e Estabelecimento.
            String cleanCNPJ = document.replaceAll("[^0-9A-Za-z]", "").toUpperCase();
            return validateCNPJ(cleanCNPJ);
        }

        return false;
    }

    private boolean validateCPF(String cpf) {
        if (cpf.length() != 11) {
            return false;
        }

        if (isSequential(cpf)) {
            return false;
        }

        try {
            int sum;
            int remainder;

            sum = 0;
            for (int i = 0; i < 9; i++) {
                sum += Character.getNumericValue(cpf.charAt(i)) * (10 - i);
            }
            remainder = sum % 11;
            int firstCheckDigit = remainder < 2 ? 0 : 11 - remainder;

            if (Character.getNumericValue(cpf.charAt(9)) != firstCheckDigit) {
                return false;
            }

            sum = 0;
            for (int i = 0; i < 10; i++) {
                sum += Character.getNumericValue(cpf.charAt(i)) * (11 - i);
            }
            remainder = sum % 11;
            int secondCheckDigit = remainder < 2 ? 0 : 11 - remainder;

            return Character.getNumericValue(cpf.charAt(10)) == secondCheckDigit;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private boolean validateCNPJ(String cnpj) {
        if (cnpj.length() != 14) {
            return false;
        }

        // DV deve ser numérico
        if (!Character.isDigit(cnpj.charAt(12)) || !Character.isDigit(cnpj.charAt(13))) {
            return false;
        }

        if (isSequential(cnpj)) {
            return false;
        }

        try {
            int[] weightsFirst = {5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};
            int[] weightsSecond = {6, 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};

            int sum = 0;
            for (int i = 0; i < 12; i++) {
                sum += getCNPJNumericValue(cnpj.charAt(i)) * weightsFirst[i];
            }
            int remainder = sum % 11;
            int firstCheckDigit = remainder < 2 ? 0 : 11 - remainder;

            if (Character.getNumericValue(cnpj.charAt(12)) != firstCheckDigit) {
                return false;
            }

            sum = 0;
            for (int i = 0; i < 13; i++) {
                sum += getCNPJNumericValue(cnpj.charAt(i)) * weightsSecond[i];
            }
            remainder = sum % 11;
            int secondCheckDigit = remainder < 2 ? 0 : 11 - remainder;

            return Character.getNumericValue(cnpj.charAt(13)) == secondCheckDigit;
        } catch (Exception e) {
            return false;
        }
    }

    private int getCNPJNumericValue(char c) {
        if (Character.isDigit(c)) {
            return c - '0';
        }
        // Regra Alfanumérica 2026: ASCII - 48
        return (int) c - 48;
    }

    private boolean isSequential(String document) {
        // Para CNPJ alfanumérico, sequencial não faz muito sentido, mas mantemos para numéricos puros
        if (document.matches("\\d+")) {
            String firstDigit = String.valueOf(document.charAt(0));
            return document.chars().allMatch(c -> c == firstDigit.charAt(0));
        }
        return false;
    }
}
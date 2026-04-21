package com.atelie.ecommerce.application.validator;

import org.springframework.stereotype.Component;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

/**
 * Validador de CNPJ compatível com o novo modelo Alfanumérico da Receita Federal (Julho/2026).
 * As 12 primeiras posições podem conter letras e números.
 * Os 2 últimos dígitos (DV) permanecem exclusivamente numéricos.
 * 
 * Regra de Cálculo: Letras são convertidas para valores numéricos usando (ASCII - 48).
 * Fonte: https://www.gov.br/receitafederal/pt-br/assuntos/noticias/2024/outubro/cnpj-tera-letras-e-numeros-a-partir-de-julho-de-2026
 */
@Component
public class ValidCNPJValidator implements ConstraintValidator<ValidCNPJ, String> {

    @Override
    public boolean isValid(String cnpj, ConstraintValidatorContext context) {
        if (cnpj == null || cnpj.isBlank()) {
            return true;
        }

        // Remove apenas formatação (não-alfanuméricos)
        // O novo CNPJ PODE conter letras.
        String cleanCNPJ = cnpj.replaceAll("[^0-9A-Za-z]", "").toUpperCase();

        if (cleanCNPJ.length() != 14) {
            return false;
        }

        // Validação básica: os 2 últimos dígitos DEVEM ser numéricos
        if (!Character.isDigit(cleanCNPJ.charAt(12)) || !Character.isDigit(cleanCNPJ.charAt(13))) {
            return false;
        }

        // CNPJs sequenciais numéricos continuam inválidos (opcional, mantido por segurança para legados)
        if (isSequentialNumeric(cleanCNPJ)) {
            return false;
        }

        return validateCheckDigits(cleanCNPJ);
    }

    private boolean isSequentialNumeric(String cnpj) {
        // Apenas aplica para CNPJs puramente numéricos
        if (!cnpj.matches("\\d{14}")) return false;
        char firstDigit = cnpj.charAt(0);
        return cnpj.chars().allMatch(c -> c == firstDigit);
    }

    private boolean validateCheckDigits(String cnpj) {
        try {
            int[] weightsFirst = {5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};
            int[] weightsSecond = {6, 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};

            // Cálculo do Primeiro Dígito
            int sum = 0;
            for (int i = 0; i < 12; i++) {
                sum += getNumericValue(cnpj.charAt(i)) * weightsFirst[i];
            }
            int remainder = sum % 11;
            int firstCheckDigit = remainder < 2 ? 0 : 11 - remainder;

            if (Character.getNumericValue(cnpj.charAt(12)) != firstCheckDigit) {
                return false;
            }

            // Cálculo do Segundo Dígito
            sum = 0;
            for (int i = 0; i < 13; i++) {
                // Para o 13º dígito (que é o primeiro DV), ele é garantido numérico pelo isValid()
                sum += getNumericValue(cnpj.charAt(i)) * weightsSecond[i];
            }
            remainder = sum % 11;
            int secondCheckDigit = remainder < 2 ? 0 : 11 - remainder;

            return Character.getNumericValue(cnpj.charAt(13)) == secondCheckDigit;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Converte caracteres para valor numérico conforme regra da RFB:
     * - '0'-'9' -> 0-9
     * - 'A'-'Z' -> ASCII - 48 (A=17, B=18, C=19...)
     */
    private int getNumericValue(char c) {
        if (Character.isDigit(c)) {
            return c - '0';
        }
        // Regra Alfanumérica: Valor = ASCII - 48
        return (int) c - 48;
    }
}
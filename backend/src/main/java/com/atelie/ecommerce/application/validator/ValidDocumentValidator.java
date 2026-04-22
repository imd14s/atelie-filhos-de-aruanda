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

	private boolean validateCPF(String cpfNumber) {
		if (cpfNumber.length() != 11) {
			return false;
		}

		if (isSequential(cpfNumber)) {
			return false;
		}

		try {
			int digitSum;
			int remainder;

			digitSum = 0;
			for (int index = 0; index < 9; index++) {
				digitSum += Character.getNumericValue(cpfNumber.charAt(index)) * (10 - index);
			}
			remainder = digitSum % 11;
			int firstCheckDigit = remainder < 2 ? 0 : 11 - remainder;

			if (Character.getNumericValue(cpfNumber.charAt(9)) != firstCheckDigit) {
				return false;
			}

			digitSum = 0;
			for (int index = 0; index < 10; index++) {
				digitSum += Character.getNumericValue(cpfNumber.charAt(index)) * (11 - index);
			}
			remainder = digitSum % 11;
			int secondCheckDigit = remainder < 2 ? 0 : 11 - remainder;

			return Character.getNumericValue(cpfNumber.charAt(10)) == secondCheckDigit;
		} catch (NumberFormatException exception) {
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

			int digitSum = 0;
			for (int index = 0; index < 12; index++) {
				digitSum += getCNPJNumericValue(cnpj.charAt(index)) * weightsFirst[index];
			}
			int remainder = digitSum % 11;
			int firstCheckDigit = remainder < 2 ? 0 : 11 - remainder;

			if (Character.getNumericValue(cnpj.charAt(12)) != firstCheckDigit) {
				return false;
			}

			digitSum = 0;
			for (int index = 0; index < 13; index++) {
				digitSum += getCNPJNumericValue(cnpj.charAt(index)) * weightsSecond[index];
			}
			remainder = digitSum % 11;
			int secondCheckDigit = remainder < 2 ? 0 : 11 - remainder;

			return Character.getNumericValue(cnpj.charAt(13)) == secondCheckDigit;
		} catch (Exception exception) {
			return false;
		}
	}

	private int getCNPJNumericValue(char character) {
		if (Character.isDigit(character)) {
			return character - '0';
		}
		// Regra Alfanumérica 2026: ASCII - 48
		return (int) character - 48;
	}

	private boolean isSequential(String document) {
		// Para CNPJ alfanumérico, sequencial não faz muito sentido, mas mantemos para
		// numéricos puros
		if (document.matches("\\d+")) {
			String firstDigit = String.valueOf(document.charAt(0));
			return document.chars().allMatch(character -> character == firstDigit.charAt(0));
		}
		return false;
	}
}

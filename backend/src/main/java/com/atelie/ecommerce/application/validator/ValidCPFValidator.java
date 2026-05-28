package com.atelie.ecommerce.application.validator;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import org.springframework.stereotype.Component;

@Component
public class ValidCPFValidator implements ConstraintValidator<ValidCPF, String> {

	@Override
	public boolean isValid(String cpfValue, ConstraintValidatorContext context) {
		if (cpfValue == null || cpfValue.isBlank()) {
			return true;
		}

		if (cpfValue.contains(" ")) {
			return false;
		}
		String cleanCPF = cpfValue.replaceAll("\\D", "");

		if (cleanCPF.length() != 11) {
			return false;
		}

		if (isSequential(cleanCPF)) {
			return false;
		}

		return validateCheckDigits(cleanCPF);
	}

	private boolean isSequential(String cpfNumber) {
		String firstDigit = String.valueOf(cpfNumber.charAt(0));
		return cpfNumber.chars().allMatch(character -> character == firstDigit.charAt(0));
	}

	private boolean validateCheckDigits(String cpfNumber) {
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
}

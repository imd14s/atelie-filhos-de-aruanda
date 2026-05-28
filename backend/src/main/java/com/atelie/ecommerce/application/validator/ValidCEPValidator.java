package com.atelie.ecommerce.application.validator;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import org.springframework.stereotype.Component;

@Component
public class ValidCEPValidator implements ConstraintValidator<ValidCEP, String> {

	private static final String CEP_REGEX = "^\\d{5}-?\\d{3}$";

	@Override
	public boolean isValid(String postalCodeValue, ConstraintValidatorContext context) {
		if (postalCodeValue == null || postalCodeValue.isBlank()) {
			return true;
		}

		String cleanCEP = postalCodeValue.replaceAll("-", "");

		if (cleanCEP.length() != 8) {
			return false;
		}

		if (!cleanCEP.matches("\\d+")) {
			return false;
		}

		if (!postalCodeValue.matches(CEP_REGEX)) {
			return false;
		}

		return true;
	}
}

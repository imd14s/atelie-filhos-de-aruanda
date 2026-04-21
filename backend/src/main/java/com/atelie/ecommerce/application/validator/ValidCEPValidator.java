package com.atelie.ecommerce.application.validator;

import org.springframework.stereotype.Component;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

@Component
public class ValidCEPValidator implements ConstraintValidator<ValidCEP, String> {

    private static final String CEP_REGEX = "^\\d{5}-?\\d{3}$";

@Override
	public boolean isValid(String cep, ConstraintValidatorContext context) {
		if (cep == null || cep.isBlank()) {
			return true;
		}

		String cleanCEP = cep.replaceAll("-", "");

		if (cleanCEP.length() != 8) {
			return false;
		}

		if (!cleanCEP.matches("\\d+")) {
			return false;
		}

		if (!cep.matches(CEP_REGEX)) {
			return false;
		}

		return true;
	}
}
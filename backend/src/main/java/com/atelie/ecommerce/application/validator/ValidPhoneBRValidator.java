package com.atelie.ecommerce.application.validator;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import org.springframework.stereotype.Component;

@Component
public class ValidPhoneBRValidator implements ConstraintValidator<ValidPhoneBR, String> {

	private static final String PHONE_REGEX = "^(\\+55\\s?)?(\\(\\d{2}\\)\\s?)?\\d{4,5}[-\\s]?\\d{4}$";

	@Override
	public boolean isValid(String phone, ConstraintValidatorContext context) {
		if (phone == null || phone.isBlank()) {
			return true;
		}

		String cleanPhone = phone.replaceAll("[\\s\\-()+]", "");

		if (cleanPhone.length() < 10 || cleanPhone.length() > 13) {
			return false;
		}

		if (!cleanPhone.matches("\\d+")) {
			return false;
		}

		if (phone.startsWith("+55")) {
			if (cleanPhone.length() < 12 || cleanPhone.length() > 13) {
				return false;
			}
			String areaCode = cleanPhone.substring(0, 2);
			if (areaCode.equals("00")) {
				return false;
			}
			return true;
		}

		if (!phone.matches(PHONE_REGEX)) {
			if (cleanPhone.length() >= 10 && cleanPhone.length() <= 11) {
				String areaCode = cleanPhone.substring(0, 2);
				if (areaCode.equals("00")) {
					return false;
				}
				return true;
			}
			return false;
		}

		return true;
	}
}

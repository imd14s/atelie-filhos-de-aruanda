package com.atelie.ecommerce.application.validator;

import java.net.MalformedURLException;
import java.net.URL;
import java.util.Set;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import org.springframework.stereotype.Component;

@Component
public class ValidMediaUrlValidator implements ConstraintValidator<ValidMediaUrl, String> {

    private static final Set<String> ALLOWED_DOMAINS = Set.of("res.cloudinary.com", "lh3.googleusercontent.com",
            "localhost", "minio", "ateliefilhosdearuanda.com.br");

	private static final String GOOGLE_AVATAR_DOMAIN = "lh3.googleusercontent.com";

	@Override
	public boolean isValid(String mediaUrl, ConstraintValidatorContext context) {
		if (mediaUrl == null || mediaUrl.isBlank()) {
			return true;
		}

		String trimmedUrl = mediaUrl.trim();

		if (!trimmedUrl.startsWith("http://") && !trimmedUrl.startsWith("https://")) {
			return false;
		}

		try {
			URL parsedUrl = new URL(trimmedUrl);
			String host = parsedUrl.getHost();

			if (!ALLOWED_DOMAINS.contains(host) && !host.endsWith(".ateliefilhosdearuanda.com.br")) {
				return false;
			}

			if (host.equals(GOOGLE_AVATAR_DOMAIN) && !isGoogleAvatarUrl(trimmedUrl)) {
				return false;
			}

			return true;
		} catch (MalformedURLException exception) {
			return false;
		}
	}

	private boolean isGoogleAvatarUrl(String mediaUrl) {
		return mediaUrl.toLowerCase().contains("/a/") || mediaUrl.toLowerCase().contains("/photo");
	}
}

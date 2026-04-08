package com.atelie.ecommerce.application.validator;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.net.MalformedURLException;
import java.net.URL;
import java.util.Set;

import org.springframework.stereotype.Component;

@Component
public class ValidMediaUrlValidator implements ConstraintValidator<ValidMediaUrl, String> {

    private static final Set<String> ALLOWED_DOMAINS = Set.of(
        "res.cloudinary.com",
        "lh3.googleusercontent.com"
    );

    private static final String CLOUDINARY_DOMAIN = "res.cloudinary.com";
    private static final String GOOGLE_AVATAR_DOMAIN = "lh3.googleusercontent.com";

    @Override
    public boolean isValid(String url, ConstraintValidatorContext context) {
        if (url == null || url.isBlank()) {
            return true;
        }

        String trimmedUrl = url.trim();

        if (!trimmedUrl.startsWith("http://") && !trimmedUrl.startsWith("https://")) {
            return false;
        }

        try {
            URL parsedUrl = new URL(trimmedUrl);
            String host = parsedUrl.getHost();

            if (!ALLOWED_DOMAINS.contains(host)) {
                return false;
            }

            if (host.equals(GOOGLE_AVATAR_DOMAIN) && !isGoogleAvatarUrl(trimmedUrl)) {
                return false;
            }

            if (host.equals(CLOUDINARY_DOMAIN) && !isCloudinaryUrl(trimmedUrl)) {
                return false;
            }

            return true;
        } catch (MalformedURLException e) {
            return false;
        }
    }

    private boolean isCloudinaryUrl(String url) {
        String lowerUrl = url.toLowerCase();
        return lowerUrl.contains("/image/upload") || lowerUrl.contains("/video/upload");
    }

    private boolean isGoogleAvatarUrl(String url) {
        return url.toLowerCase().contains("/a/") || url.toLowerCase().contains("/photo");
    }
}
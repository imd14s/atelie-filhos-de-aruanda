package com.atelie.ecommerce.application.service.config;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;
import java.util.regex.Pattern;

public final class WebhookUrlValidator {

    private WebhookUrlValidator() {}

    private static final Pattern IP_LITERAL = Pattern.compile("^\\d+\\.\\d+\\.\\d+\\.\\d+$");

    private static final List<Pattern> PRIVATE_IP_PATTERNS = List.of(
        Pattern.compile("^10\\..*"),
        Pattern.compile("^172\\.(1[6-9]|2\\d|3[01])\\..*"),
        Pattern.compile("^192\\.168\\..*"),
        Pattern.compile("^127\\..*"),
        Pattern.compile("^169\\.254\\..*"),
        Pattern.compile("^0\\.0\\.0\\.0$")
    );

    private static final List<String> BLOCKED_HOSTS = List.of(
        "localhost",
        "localhost.localdomain"
    );

    public static ValidationResult validate(String url) {
        if (url == null || url.isBlank()) {
            return new ValidationResult(false, "URL não pode estar vazia.", "MEDIUM");
        }

        URI parsed;
        try {
            parsed = new URI(url.trim());
        } catch (URISyntaxException exception) {
            return new ValidationResult(false, "URL malformada.", "MEDIUM");
        }

        if (!"https".equalsIgnoreCase(parsed.getScheme())) {
            return new ValidationResult(false, "URL deve usar HTTPS.", "HIGH");
        }

        String host = parsed.getHost();
        if (host == null || host.isBlank()) {
            return new ValidationResult(false, "URL malformada (host ausente).", "MEDIUM");
        }

        String lowerHost = host.toLowerCase();

        if (BLOCKED_HOSTS.contains(lowerHost)) {
            return new ValidationResult(false, "Host não permitido (localhost).", "HIGH");
        }

        if (IP_LITERAL.matcher(host).matches()) {
            for (Pattern pattern : PRIVATE_IP_PATTERNS) {
                if (pattern.matcher(host).matches()) {
                    return new ValidationResult(false,
                        "Host não permitido (IP privado ou reservado).", "HIGH");
                }
            }
        }

        if (lowerHost.equals("::1")) {
            return new ValidationResult(false,
                "Host não permitido (loopback IPv6).", "HIGH");
        }

        return new ValidationResult(true, null, null);
    }

    public record ValidationResult(boolean safe, String reason, String securityLevel) {}
}

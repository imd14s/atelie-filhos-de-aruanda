package com.atelie.ecommerce.application.service.config;

import static org.junit.jupiter.api.Assertions.*;

import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

@DisplayName("[DDT] WebhookUrlValidator - notification_url HTTPS + public host validation")
class WebhookUrlValidatorDDTTest {

    record WebhookUrlScenario(
        String scenarioId,
        String description,
        String securityLevel,
        String input,
        boolean expectedSafe,
        String expectedReasonContains
    ) {}

    static Stream<WebhookUrlScenario> provideScenarios() {
        return Stream.of(
            new WebhookUrlScenario("T01",
                "URL HTTPS pública válida",
                "LOW",
                "https://api.minhaloja.com/api/webhooks/mercadopago",
                true, null),

            new WebhookUrlScenario("SEC01",
                "URL http: (não HTTPS)",
                "HIGH",
                "http://api.minhaloja.com/api/webhooks/mercadopago",
                false, "HTTPS"),

            new WebhookUrlScenario("SEC02",
                "javascript: URI",
                "CRITICAL",
                "javascript:alert(1)",
                false, "HTTPS"),

            new WebhookUrlScenario("SEC03",
                "file:// URI",
                "CRITICAL",
                "file:///etc/passwd",
                false, "HTTPS"),

            new WebhookUrlScenario("SEC04",
                "IP RFC1918 (192.168.x.x)",
                "HIGH",
                "https://192.168.1.1/api/webhooks/mercadopago",
                false, "IP privado"),

            new WebhookUrlScenario("SEC05",
                "IP link-local AWS metadata (169.254.169.254)",
                "CRITICAL",
                "https://169.254.169.254/latest/meta-data/",
                false, "IP privado"),

            new WebhookUrlScenario("SEC06",
                "localhost",
                "HIGH",
                "https://localhost/api/webhooks/mercadopago",
                false, "localhost"),

            new WebhookUrlScenario("SEC07",
                "IP 10.x.x.x (RFC1918)",
                "HIGH",
                "https://10.0.0.1/webhook",
                false, "IP privado"),

            new WebhookUrlScenario("SEC08",
                "IP 172.16.x.x (RFC1918)",
                "HIGH",
                "https://172.16.0.1/webhook",
                false, "IP privado"),

            new WebhookUrlScenario("SEC09",
                "IP 127.0.0.1 (loopback)",
                "HIGH",
                "https://127.0.0.1/webhook",
                false, "IP privado"),

            new WebhookUrlScenario("SEC10",
                "IP 0.0.0.0",
                "HIGH",
                "https://0.0.0.0/webhook",
                false, "IP privado"),

            new WebhookUrlScenario("BV01",
                "string vazia",
                "MEDIUM",
                "",
                false, "vazia"),

            new WebhookUrlScenario("BV02",
                "URL malformada",
                "MEDIUM",
                "htt p://x",
                false, "malformada"),

            new WebhookUrlScenario("BV03",
                "null input",
                "MEDIUM",
                null,
                false, "vazia")
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("provideScenarios")
    @DisplayName("[WEBHOOK-URL] validate notification_url safety")
    void validateWebhookUrl(WebhookUrlScenario scenario) {
        WebhookUrlValidator.ValidationResult result = WebhookUrlValidator.validate(scenario.input());

        assertEquals(scenario.expectedSafe(), result.safe(),
            "safe mismatch for " + scenario.scenarioId());

        if (!scenario.expectedSafe() && scenario.expectedReasonContains() != null) {
            assertNotNull(result.reason(), "reason must not be null for failing scenario");
            assertTrue(result.reason().contains(scenario.expectedReasonContains()),
                "reason must contain '" + scenario.expectedReasonContains()
                + "' but was: " + result.reason());
        }

        if (scenario.expectedSafe()) {
            assertNull(result.reason(), "reason must be null for safe URL");
        }
    }
}

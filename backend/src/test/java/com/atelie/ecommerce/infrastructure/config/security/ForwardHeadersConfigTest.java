package com.atelie.ecommerce.infrastructure.config.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

/**
 * Smoke test for forward-headers-strategy: FRAMEWORK configuration.
 * Validates that the Spring Boot context loads with the framework
 * strategy and internal-proxies config without errors, and that
 * the health endpoint responds correctly with forwarded headers.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles({ "test", "forwardheaders" })
@DisplayName("Integration: Forward Headers Config Smoke Test")
class ForwardHeadersConfigTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @org.junit.jupiter.api.Test
    @DisplayName("[CF] Health endpoint responds OK with X-Forwarded-For header")
    void healthEndpointWithForwardedHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.set("X-Forwarded-For", "1.2.3.4");
        headers.set("X-Forwarded-Proto", "https");
        HttpEntity<Void> entity = new HttpEntity<>(headers);

        ResponseEntity<String> response = restTemplate.exchange(
                "/api/health", HttpMethod.GET, entity, String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @org.junit.jupiter.api.Test
    @DisplayName("[CF] Health endpoint responds OK without forwarded headers")
    void healthEndpointWithoutForwardedHeaders() {
        ResponseEntity<String> response = restTemplate.getForEntity("/api/health", String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }
}

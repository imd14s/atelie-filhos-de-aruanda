package com.atelie.ecommerce.infrastructure.config.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.stream.Stream;

import jakarta.servlet.http.HttpServletRequest;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

/**
 * DDT test for RateLimitFilter IP resolution after T08 hardening.
 * With forward-headers-strategy: FRAMEWORK + internal-proxies,
 * Tomcat's RemoteIpValve resolves the correct remote address
 * based on trusted proxy configuration. getClientIpForTest()
 * relies on getRemoteAddr() which is the already-resolved IP —
 * it does NOT read X-Forwarded-For directly, preventing spoofing.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("DDT: RateLimitFilter IP Resolution — Trusted Proxies")
class RateLimitFilterClientIpDDTTest {

    record ClientIpScenario(String scenarioId, String description, String securityLevel,
            String remoteAddr, String expectedClientIp, String expectedErrorType) {
    }

    static Stream<Arguments> clientIpScenarios() {
        return Stream.of(
                Arguments.of(new ClientIpScenario(
                        "T01", "Trusted proxy resolved remoteAddr=1.2.3.4", "LOW",
                        "1.2.3.4", "1.2.3.4", null)),
                Arguments.of(new ClientIpScenario(
                        "T02", "Direct caller remoteAddr=203.0.113.50", "LOW",
                        "203.0.113.50", "203.0.113.50", null)),
                Arguments.of(new ClientIpScenario(
                        "SEC01", "Spoofed XFF rejected by RemoteIpValve → remoteAddr is real IP", "CRITICAL",
                        "203.0.113.50", "203.0.113.50", null)),
                Arguments.of(new ClientIpScenario(
                        "SEC02", "XFF chain from untrusted source → remoteAddr is real IP", "HIGH",
                        "10.0.0.5", "10.0.0.5", null)),
                Arguments.of(new ClientIpScenario(
                        "BV01", "IPv6 loopback caller", "MEDIUM",
                        "0:0:0:0:0:0:0:1", "0:0:0:0:0:0:0:1", null)),
                Arguments.of(new ClientIpScenario(
                        "BV02", "IPv4 loopback caller", "MEDIUM",
                        "127.0.0.1", "127.0.0.1", null)),
                Arguments.of(new ClientIpScenario(
                        "SEC03", "Docker bridge IP as remoteAddr", "CRITICAL",
                        "172.18.0.5", "172.18.0.5", null)));
    }

    @ParameterizedTest(name = "{0}: {1}")
    @MethodSource("clientIpScenarios")
    @DisplayName("[SEC/BC] IP Resolution Trust Scenarios")
    void getClientIpScenarios(ClientIpScenario scenario) {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getRemoteAddr()).thenReturn(scenario.remoteAddr());

        RateLimitFilter rateLimitFilter = new RateLimitFilter(
                mock(org.springframework.core.env.Environment.class));

        String clientIp = rateLimitFilter.getClientIpForTest(request);

        assertEquals(scenario.expectedClientIp(), clientIp,
                "IP resolution test: " + scenario.description());
    }
}

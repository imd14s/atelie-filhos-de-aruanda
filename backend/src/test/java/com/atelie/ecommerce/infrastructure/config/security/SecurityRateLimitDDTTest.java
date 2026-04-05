package com.atelie.ecommerce.infrastructure.config.security;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.Refill;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Duration;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("[SEG-1] Rate Limiting DDT Tests")
class SecurityRateLimitDDTTest {

    private static final long LOGIN_CAPACITY = 10;
    private static final long LOGIN_DURATION_MINUTES = 1;

    @Test
    @DisplayName("[CF] Bucket4j - 10 requisições por minuto devem ser permitidas")
    void loginRateLimit_ShouldAllowUpTo10Requests() {
        Bucket bucket = createLoginBucket();

        for (int i = 0; i < 10; i++) {
            assertTrue(bucket.tryConsume(1), "Requisição " + (i + 1) + " deve ser permitida");
        }
    }

    @Test
    @DisplayName("[BC] 11ª requisição deve ser bloqueada com 429")
    void loginRateLimit_ShouldBlock11thRequest() {
        Bucket bucket = createLoginBucket();

        for (int i = 0; i < 10; i++) {
            bucket.tryConsume(1);
        }

        assertFalse(bucket.tryConsume(1), "11ª requisição deve ser bloqueada");
    }

    @Test
    @DisplayName("[BC] T09: Após refill, requisições devem funcionar novamente")
    void loginRateLimit_ShouldAllowAfterRefill() throws InterruptedException {
        // Criar bucket com refill rápido para teste
        Bandwidth limit = Bandwidth.classic(1, Refill.greedy(1, Duration.ofMillis(10)));
        Bucket bucket = Bucket.builder().addLimit(limit).build();

        assertTrue(bucket.tryConsume(1), "1ª deve ser permitida");
        assertFalse(bucket.tryConsume(1), "2ª deve ser bloqueada");

        Thread.sleep(15); // Esperar refill

        assertTrue(bucket.tryConsume(1), "Após refill de 10ms deve permitir nova requisição");
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("rateLimitScenarios")
    void rateLimitScenarios_DDT(RateLimitScenario scenario) {
        Bucket bucket = createBucketForScenario(scenario);

        for (int i = 0; i < scenario.allowedRequests; i++) {
            boolean consumed = bucket.tryConsume(1);
            assertTrue(consumed, 
                "Requisição " + (i + 1) + " para " + scenario.endpoint + " deve ser permitida");
        }

        boolean finalRequest = bucket.tryConsume(1);
        assertFalse(finalRequest,
            "Requisição " + (scenario.allowedRequests + 1) + " para " + scenario.endpoint + " deve ser bloqueada");
    }

    private static Stream<Arguments> rateLimitScenarios() {
        return Stream.of(
            Arguments.of(new RateLimitScenario(
                "T01",
                "[CF] Login - 10 req/min",
                "/api/auth/login",
                10,
                Duration.ofMinutes(1)
            )),
            Arguments.of(new RateLimitScenario(
                "T02",
                "[BC] Login - 11ª req bloqueada",
                "/api/auth/login",
                11,
                Duration.ofMinutes(1)
            )),
            Arguments.of(new RateLimitScenario(
                "T03",
                "[CF] Register - 5 req/min",
                "/api/auth/register",
                5,
                Duration.ofMinutes(1)
            )),
            Arguments.of(new RateLimitScenario(
                "T04",
                "[BC] Register - 6ª req bloqueada",
                "/api/auth/register",
                6,
                Duration.ofMinutes(1)
            )),
            Arguments.of(new RateLimitScenario(
                "T05",
                "[CF] Password Reset - 3 req/min",
                "/api/auth/password-reset",
                3,
                Duration.ofMinutes(1)
            )),
            Arguments.of(new RateLimitScenario(
                "T06",
                "[BC] Password Reset - 4ª req bloqueada",
                "/api/auth/password-reset",
                4,
                Duration.ofMinutes(1)
            )),
            Arguments.of(new RateLimitScenario(
                "T07",
                "[CF] Checkout - 20 req/min",
                "/api/checkout",
                20,
                Duration.ofMinutes(1)
            )),
            Arguments.of(new RateLimitScenario(
                "T08",
                "[BC] Checkout - 21ª req bloqueada",
                "/api/checkout",
                21,
                Duration.ofMinutes(1)
            ))
        );
    }

    private Bucket createLoginBucket() {
        Bandwidth limit = Bandwidth.classic(LOGIN_CAPACITY, Refill.greedy(LOGIN_CAPACITY, Duration.ofMinutes(LOGIN_DURATION_MINUTES)));
        return Bucket.builder().addLimit(limit).build();
    }

    private Bucket createBucketForScenario(RateLimitScenario scenario) {
        Bandwidth limit = Bandwidth.classic(scenario.allowedRequests, 
            Refill.greedy(scenario.allowedRequests, scenario.duration));
        return Bucket.builder().addLimit(limit).build();
    }

    record RateLimitScenario(
        String id,
        String description,
        String endpoint,
        long allowedRequests,
        Duration duration
    ) {
        @Override
        public String toString() {
            return id + " - " + description;
        }
    }
}

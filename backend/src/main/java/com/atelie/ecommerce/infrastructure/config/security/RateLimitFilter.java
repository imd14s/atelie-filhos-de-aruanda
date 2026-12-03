package com.atelie.ecommerce.infrastructure.config.security;

import java.io.IOException;
import java.time.Duration;
import java.util.Arrays;

import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.annotation.Order;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.Refill;

/**
 * Filtro de Rate Limiting por IP usando Bucket4j (Token Bucket) com Caffeine
 * Cache para eviction automática de buckets antigos.
 *
 * <p>
 * Protege endpoints sensíveis contra brute force: - /api/auth/login: 10 req/min
 * - /api/auth/register: 5 req/min - /api/auth/password-reset: 3 req/min -
 * /api/newsletter: 5 req/min - /api/checkout: 20 req/min
 *
 * <p>
 * Demais rotas: sem limitação via este filtro.
 */
@Component
@Order(1)
public class RateLimitFilter implements Filter {

	private final Cache<String, Bucket> buckets = Caffeine.newBuilder().maximumSize(10_000)
			.expireAfterAccess(Duration.ofMinutes(5)).build();

	private final Environment springEnvironment;

	@Autowired(required = false)
	private com.atelie.ecommerce.application.service.notification.StaffNotificationService staffNotificationService;
	@Autowired(required = false)
	private com.atelie.ecommerce.application.service.notification.AlertDeduplicationService alertDeduplicationService;

	public RateLimitFilter(Environment springEnvironment) {
		this.springEnvironment = springEnvironment;
	}

	@Override
	public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
			throws IOException, ServletException {

		// Bypass para testes de integração
		if (Arrays.asList(springEnvironment.getActiveProfiles()).contains("test")) {
			chain.doFilter(request, response);
			return;
		}

		HttpServletRequest httpRequest = (HttpServletRequest) request;
		String path = httpRequest.getRequestURI();
		String method = httpRequest.getMethod();

		RateConfig config = resolveRateConfig(path, method);
		if (config == null) {
			chain.doFilter(request, response);
			return;
		}

        String clientIp = getClientIpForTest(httpRequest);
    String rateLimitKey = clientIp + ":" + config.name;

		Bucket bucket = buckets.get(rateLimitKey, keyString -> createBucket(config));

		if (bucket.tryConsume(1)) {
			chain.doFilter(request, response);
		} else {
			sendRateLimitAbuseAlert(clientIp, path);
			HttpServletResponse httpResponse = (HttpServletResponse) response;
			httpResponse.setStatus(429);
			httpResponse.setContentType("application/json");
			httpResponse.getWriter().write(
					"{\"error\":\"TOO_MANY_REQUESTS\",\"message\":\"Muitas tentativas. Aguarde antes de tentar novamente.\"}");
		}
	}

	private RateConfig resolveRateConfig(String path, String method) {
		if ("POST".equals(method) && path.startsWith("/api/auth/login")) {
			return new RateConfig("login", 10, Duration.ofMinutes(1));
		}
		if ("POST".equals(method) && path.startsWith("/api/auth/register")) {
			return new RateConfig("register", 5, Duration.ofMinutes(1));
		}
		if ("POST".equals(method) && path.startsWith("/api/auth/password-reset")) {
			return new RateConfig("password-reset", 3, Duration.ofMinutes(1));
		}
		if ("POST".equals(method) && path.startsWith("/api/newsletter")) {
			return new RateConfig("newsletter", 5, Duration.ofMinutes(1));
		}
		if ("POST".equals(method) && path.startsWith("/api/checkout")) {
			return new RateConfig("checkout", 20, Duration.ofMinutes(1));
		}
		if ("POST".equals(method) && path.startsWith("/api/catalog/reviews")) {
			return new RateConfig("review", 10, Duration.ofMinutes(1));
		}
		return null;
	}

	private Bucket createBucket(RateConfig config) {
		Bandwidth limit = Bandwidth.classic(config.capacity, Refill.greedy(config.capacity, config.duration));
		return Bucket.builder().addLimit(limit).build();
	}

    /**
     * Returns the client IP address for rate limiting.
     * With forward-headers-strategy: FRAMEWORK + internal-proxies,
     * Tomcat's RemoteIpValve processes X-Forwarded-For and updates
     * request.getRemoteAddr() when the caller is a trusted proxy.
     * This method relies on getRemoteAddr() which is already
     * the correct resolved IP — it does NOT read X-Forwarded-For
     * directly to avoid IP spoofing from untrusted sources.
     */
    String getClientIpForTest(HttpServletRequest request) {
        return request.getRemoteAddr();
    }

	private void sendRateLimitAbuseAlert(String clientIp, String endpoint) {
		if (staffNotificationService == null || alertDeduplicationService == null) {
			return;
		}
		String alertKey = "RATE_LIMIT_ABUSE:" + (clientIp == null ? "NA" : clientIp);
		if (!alertDeduplicationService.shouldSend(alertKey, com.atelie.ecommerce.application.service.notification.AlertDeduplicationService.P2_WINDOW,
				System.currentTimeMillis())) {
			return;
		}
		try {
			java.util.Map<String, Object> context = new java.util.HashMap<>();
			context.put("client_ip", clientIp == null ? "" : clientIp);
			context.put("endpoint", endpoint == null ? "" : endpoint);
			context.put("attempts", "0");
			staffNotificationService.notifyStaff(
					com.atelie.ecommerce.domain.notification.model.StaffNotificationType.RATE_LIMIT_ABUSE, context);
		} catch (Exception ignored) {
		}
	}

	private record RateConfig(String name, long capacity, Duration duration) {
	}
}

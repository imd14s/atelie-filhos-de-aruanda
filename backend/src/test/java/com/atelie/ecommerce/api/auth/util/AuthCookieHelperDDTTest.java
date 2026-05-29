package com.atelie.ecommerce.api.auth.util;

import static org.junit.jupiter.api.Assertions.*;

import java.util.stream.Stream;

import jakarta.servlet.http.Cookie;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

@DisplayName("AuthCookieHelper DDT Tests")
class AuthCookieHelperDDTTest {

	@ParameterizedTest(name = "{0}")
	@MethodSource("cookieScenarios")
	@DisplayName("[DDT] addTokenCookie security flags verification")
	void addTokenCookie_Scenarios(CookieScenario scenario) {
		AuthCookieHelper helper = new AuthCookieHelper(scenario.profile);
		MockHttpServletResponse response = new MockHttpServletResponse();

		helper.addTokenCookie(response, "test-token", scenario.appId);

		String setCookie = response.getHeader("Set-Cookie");
		assertNotNull(setCookie);
		assertTrue(setCookie.contains(scenario.expectedName));
		assertTrue(setCookie.contains("test-token"));
		assertTrue(setCookie.contains("HttpOnly"));
		assertEquals(scenario.expectedSecure, setCookie.contains("Secure"));
		assertTrue(setCookie.contains("SameSite=" + scenario.expectedSameSite));
		assertTrue(setCookie.contains("Max-Age=900")); // 15 minutes (aligned with JWT TTL)
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("cookieScenarios")
	@DisplayName("[DDT] addRefreshCookie issues a 30-day HttpOnly cookie with refresh_token_{app} name")
	void addRefreshCookie_Scenarios(CookieScenario scenario) {
		AuthCookieHelper helper = new AuthCookieHelper(scenario.profile);
		MockHttpServletResponse response = new MockHttpServletResponse();
		String expectedRefreshName = scenario.expectedName.replace("auth_token_", "refresh_token_");

		helper.addRefreshCookie(response, "rotating-refresh-token", scenario.appId);

		String setCookie = response.getHeader("Set-Cookie");
		assertNotNull(setCookie);
		assertTrue(setCookie.contains(expectedRefreshName));
		assertTrue(setCookie.contains("rotating-refresh-token"));
		assertTrue(setCookie.contains("HttpOnly"));
		assertEquals(scenario.expectedSecure, setCookie.contains("Secure"));
		assertTrue(setCookie.contains("SameSite=" + scenario.expectedSameSite));
		assertTrue(setCookie.contains("Max-Age=2592000")); // 30 days
	}

	@Test
	@DisplayName("[DDT] extractRefreshToken returns the cookie value scoped to the requested appId")
	void extractRefreshToken_ScopedByAppId() {
		AuthCookieHelper helper = new AuthCookieHelper("test");
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.setCookies(new Cookie("refresh_token_customer", "customer-value"),
				new Cookie("refresh_token_admin", "admin-value"));

		assertEquals("customer-value", helper.extractRefreshToken(request, "store"));
		assertEquals("admin-value", helper.extractRefreshToken(request, "dashboard"));
	}

	@Test
	@DisplayName("[DDT] extractRefreshToken returns null when the scoped cookie is missing")
	void extractRefreshToken_MissingCookieReturnsNull() {
		AuthCookieHelper helper = new AuthCookieHelper("test");
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.setCookies(new Cookie("refresh_token_admin", "admin-value"));

		assertNull(helper.extractRefreshToken(request, "store"));
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("clearCookieScenarios")
	@DisplayName("[DDT] clearTokenCookie logic verification")
	void clearTokenCookie_Scenarios(CookieScenario scenario) {
		AuthCookieHelper helper = new AuthCookieHelper(scenario.profile);
		MockHttpServletResponse response = new MockHttpServletResponse();

		helper.clearTokenCookie(response, scenario.appId);

		String setCookie = response.getHeader("Set-Cookie");
		assertNotNull(setCookie);
		assertTrue(setCookie.contains(scenario.expectedName));
		assertTrue(setCookie.contains("Max-Age=0"));
	}

	private static Stream<Arguments> cookieScenarios() {
		return Stream.of(
				// [CF] Caminho Feliz - Dev/Test
				Arguments.of(new CookieScenario("CF-01", "Dev/Test Profile - Dashboard", "test", "dashboard", "auth_token_admin", false, "Lax")),
				Arguments.of(new CookieScenario("CF-02", "Dev/Test Profile - Customer", "test", "store", "auth_token_customer", false, "Lax")),
				
				// [SI] Security Invariants - Prod
				Arguments.of(new CookieScenario("SI-01", "Prod Profile - Security Enabled", "prod", "dashboard", "auth_token_admin", true, "None")),
				Arguments.of(new CookieScenario("SI-02", "Prod Profile - Case Insensitive", "PROD", "store", "auth_token_customer", true, "None"))
		);
	}

	private static Stream<Arguments> clearCookieScenarios() {
		return Stream.of(
				Arguments.of(new CookieScenario("CL-01", "Clear Dashboard Cookie", "test", "dashboard", "auth_token_admin", false, "Lax")),
				Arguments.of(new CookieScenario("CL-02", "Clear Customer Cookie", "prod", "store", "auth_token_customer", true, "None"))
		);
	}

	record CookieScenario(
			String id,
			String description,
			String profile,
			String appId,
			String expectedName,
			boolean expectedSecure,
			String expectedSameSite
	) {
		@Override
		public String toString() {
			return id + " - " + description;
		}
	}
}

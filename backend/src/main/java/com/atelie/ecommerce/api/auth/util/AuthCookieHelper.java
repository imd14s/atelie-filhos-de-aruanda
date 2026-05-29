package com.atelie.ecommerce.api.auth.util;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

/**
 * Centralizes auth-cookie creation and lookup so individual controllers do
 * not need to know about cookie names, SameSite policy, or environment-aware
 * Secure flags.
 *
 * Two cookies are managed:
 *   - access cookie  (auth_token_{appId})        : holds the JWT, short TTL
 *   - refresh cookie (refresh_token_{appId})     : opaque rotating token
 */
@Component
public class AuthCookieHelper {

    private static final int ACCESS_TOKEN_MAX_AGE_SECONDS = 15 * 60;
    private static final int REFRESH_TOKEN_MAX_AGE_SECONDS = 30 * 24 * 60 * 60;

    private final String activeProfile;

    public AuthCookieHelper(@Value("${spring.profiles.active}") String activeProfile) {
        this.activeProfile = activeProfile;
    }

    public void addTokenCookie(HttpServletResponse response, String token, String appId) {
        writeCookie(response, accessCookieName(appId), token, ACCESS_TOKEN_MAX_AGE_SECONDS);
    }

    public void clearTokenCookie(HttpServletResponse response, String appId) {
        writeCookie(response, accessCookieName(appId), "", 0);
    }

    public void addRefreshCookie(HttpServletResponse response, String token, String appId) {
        writeCookie(response, refreshCookieName(appId), token, REFRESH_TOKEN_MAX_AGE_SECONDS);
    }

    public void clearRefreshCookie(HttpServletResponse response, String appId) {
        writeCookie(response, refreshCookieName(appId), "", 0);
    }

    /**
     * Returns the raw refresh-token value scoped to {@code appId} or
     * {@code null} when the cookie is missing. The cookie name is selected
     * strictly by appId so a customer cookie can never be replayed against
     * the dashboard refresh endpoint.
     */
    public String extractRefreshToken(HttpServletRequest request, String appId) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }
        String expectedName = refreshCookieName(appId);
        for (Cookie cookie : cookies) {
            if (expectedName.equals(cookie.getName())) {
                String value = cookie.getValue();
                return (value == null || value.isBlank()) ? null : value;
            }
        }
        return null;
    }

    private void writeCookie(HttpServletResponse response, String cookieName, String value, int maxAgeSeconds) {
        boolean isProd = "prod".equalsIgnoreCase(activeProfile);
        String sameSite = isProd ? "None" : "Lax";

        ResponseCookie cookie = ResponseCookie.from(cookieName, value).httpOnly(true).secure(isProd).path("/")
                .maxAge(maxAgeSeconds).sameSite(sameSite).build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    private String accessCookieName(String appId) {
        return "dashboard".equalsIgnoreCase(appId) ? "auth_token_admin" : "auth_token_customer";
    }

    private String refreshCookieName(String appId) {
        return "dashboard".equalsIgnoreCase(appId) ? "refresh_token_admin" : "refresh_token_customer";
    }
}

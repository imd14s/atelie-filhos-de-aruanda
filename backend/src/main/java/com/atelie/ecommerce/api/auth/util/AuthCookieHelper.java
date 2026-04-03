package com.atelie.ecommerce.api.auth.util;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import jakarta.servlet.http.HttpServletResponse;

/**
 * Helper component for managing authentication cookies.
 * Centralizes the logic for cookie creation, security, and lifecycle.
 */
@Component
public class AuthCookieHelper {

    private final String activeProfile;

    public AuthCookieHelper(@Value("${spring.profiles.active:dev}") String activeProfile) {
        this.activeProfile = activeProfile;
    }

    /**
     * Adds an authentication token cookie to the response.
     *
     * @param response The HTTP response object.
     * @param token    The JWT token.
     * @param appId    The application identifier (dashboard or store).
     */
    public void addTokenCookie(HttpServletResponse response, String token, String appId) {
        boolean isProd = "prod".equalsIgnoreCase(activeProfile);
        String cookieName = getCookieName(appId);
        String sameSite = isProd ? "None" : "Lax";

        ResponseCookie cookie = ResponseCookie.from(cookieName, token)
                .httpOnly(true)
                .secure(isProd)
                .path("/")
                .maxAge(7 * 24 * 60 * 60) // 7 days
                .sameSite(sameSite)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    /**
     * Clears the authentication token cookie from the response.
     *
     * @param response The HTTP response object.
     * @param appId    The application identifier (dashboard or store).
     */
    public void clearTokenCookie(HttpServletResponse response, String appId) {
        boolean isProd = "prod".equalsIgnoreCase(activeProfile);
        String cookieName = getCookieName(appId);
        String sameSite = isProd ? "None" : "Lax";

        ResponseCookie cookie = ResponseCookie.from(cookieName, "")
                .httpOnly(true)
                .secure(isProd)
                .path("/")
                .maxAge(0)
                .sameSite(sameSite)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    private String getCookieName(String appId) {
        return "dashboard".equalsIgnoreCase(appId) ? "auth_token_admin" : "auth_token_customer";
    }
}

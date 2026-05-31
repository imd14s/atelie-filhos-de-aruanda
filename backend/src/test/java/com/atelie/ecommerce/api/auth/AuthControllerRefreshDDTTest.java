package com.atelie.ecommerce.api.auth;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.UUID;

import jakarta.servlet.http.Cookie;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import com.atelie.ecommerce.application.dto.auth.IssuedRefreshToken;
import com.atelie.ecommerce.application.dto.auth.LoginResponse;
import com.atelie.ecommerce.application.service.auth.AuthService;
import com.atelie.ecommerce.application.service.auth.RefreshTokenService;
import com.atelie.ecommerce.domain.exception.UnauthorizedException;

/**
 * DDT for POST /api/auth/refresh.
 *
 * Scenario ids: T## happy path, SEC## security invariants.
 * SecurityLevel mapped per row to keep parity with project convention.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("DDT: AuthController.refresh (rotation, reuse detection, missing cookie)")
class AuthControllerRefreshDDTTest {

    private static final String STORE_APP_ID = "store";
    private static final String CUSTOMER_ACCESS_COOKIE = "auth_token_customer";
    private static final String CUSTOMER_REFRESH_COOKIE = "refresh_token_customer";

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AuthService authService;

    @MockBean
    private RefreshTokenService refreshTokenService;

    @Test
    @DisplayName("T01: rotates refresh cookie, returns new access JWT and resets both cookies")
    void rotatesRefreshCookieAndReturnsNewAccessJwt() throws Exception {
        String oldRawRefresh = "old-refresh-token-value-XYZ";
        String newRawRefresh = "new-refresh-token-value-ABC";
        UUID userId = UUID.randomUUID();
        IssuedRefreshToken issued = new IssuedRefreshToken(newRawRefresh, UUID.randomUUID(),
                LocalDateTime.now().plusDays(30), userId, STORE_APP_ID);

        given(refreshTokenService.rotate(eq(oldRawRefresh), anyString(), anyString(), any(Duration.class)))
                .willReturn(issued);
        given(authService.issueAccessTokenForRefresh(userId, STORE_APP_ID))
                .willReturn(LoginResponse.builder().token("fresh-jwt").id(userId).email("user@test.com")
                        .role("CUSTOMER").build());

        mockMvc.perform(post("/api/auth/refresh").header("X-App-ID", STORE_APP_ID)
                .cookie(new Cookie(CUSTOMER_REFRESH_COOKIE, oldRawRefresh)).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(cookie().exists(CUSTOMER_ACCESS_COOKIE))
                .andExpect(cookie().httpOnly(CUSTOMER_ACCESS_COOKIE, true))
                .andExpect(cookie().exists(CUSTOMER_REFRESH_COOKIE))
                .andExpect(cookie().httpOnly(CUSTOMER_REFRESH_COOKIE, true))
                .andExpect(cookie().value(CUSTOMER_REFRESH_COOKIE, newRawRefresh));
    }

    @Test
    @DisplayName("SEC01: missing refresh cookie → 401, never touches RefreshTokenService.rotate")
    void missingRefreshCookieReturnsUnauthorized() throws Exception {
        mockMvc.perform(post("/api/auth/refresh").header("X-App-ID", STORE_APP_ID).with(csrf()))
                .andExpect(status().isUnauthorized());

        verify(refreshTokenService, never()).rotate(anyString(), anyString(), anyString(), any(Duration.class));
    }

    @Test
    @DisplayName("SEC02: refresh token rejected by service (forged) → 401 and refresh cookie is cleared")
    void forgedRefreshTokenReturnsUnauthorizedAndClearsCookie() throws Exception {
        given(refreshTokenService.rotate(anyString(), anyString(), anyString(), any(Duration.class)))
                .willThrow(new UnauthorizedException("Invalid refresh token."));

        mockMvc.perform(post("/api/auth/refresh").header("X-App-ID", STORE_APP_ID)
                .cookie(new Cookie(CUSTOMER_REFRESH_COOKIE, "forged-payload")).with(csrf()))
                .andExpect(status().isUnauthorized())
                .andExpect(cookie().maxAge(CUSTOMER_REFRESH_COOKIE, 0));
    }

    @Test
    @DisplayName("SEC03: reuse detection bubbles up as 401 (service already revoked the family)")
    void reuseDetectionReturnsUnauthorized() throws Exception {
        given(refreshTokenService.rotate(anyString(), anyString(), anyString(), any(Duration.class)))
                .willThrow(new UnauthorizedException("Refresh token reuse detected."));

        mockMvc.perform(post("/api/auth/refresh").header("X-App-ID", STORE_APP_ID)
                .cookie(new Cookie(CUSTOMER_REFRESH_COOKIE, "stolen-token")).with(csrf()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("SEC04: wrong-app cookie (admin cookie + store header) → 401, no rotation")
    void wrongAppCookieIsIgnored() throws Exception {
        mockMvc.perform(post("/api/auth/refresh").header("X-App-ID", STORE_APP_ID)
                .cookie(new Cookie("refresh_token_admin", "admin-refresh")).with(csrf()))
                .andExpect(status().isUnauthorized());

        verify(refreshTokenService, never()).rotate(anyString(), anyString(), anyString(), any(Duration.class));
    }
}

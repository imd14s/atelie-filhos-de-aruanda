package com.atelie.ecommerce.application.dto.auth;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Value returned by RefreshTokenService when a new refresh token is issued or
 * rotated. The raw token MUST be delivered to the client via an HttpOnly
 * cookie; nothing else stores it.
 *
 * @param rawToken   the opaque token value (base64url, &gt;= 256 bits entropy)
 * @param familyId   identifies the login session across rotations
 * @param expiresAt  absolute expiration timestamp
 * @param userId     the user the token belongs to (caller may need it to mint
 *                   a fresh access JWT without re-querying)
 * @param appId      origin application (store / dashboard)
 */
public record IssuedRefreshToken(String rawToken, UUID familyId, LocalDateTime expiresAt, UUID userId,
        String appId) {
}

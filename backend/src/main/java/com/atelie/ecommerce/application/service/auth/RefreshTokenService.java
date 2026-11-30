package com.atelie.ecommerce.application.service.auth;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.application.dto.auth.IssuedRefreshToken;
import com.atelie.ecommerce.domain.exception.UnauthorizedException;
import com.atelie.ecommerce.infrastructure.persistence.auth.JpaRefreshTokenRepository;
import com.atelie.ecommerce.infrastructure.persistence.auth.entity.RefreshTokenEntity;

/**
 * Manages the refresh-token lifecycle: issue, rotate (with reuse detection),
 * revoke, and cleanup. The opaque token sent to the client is never persisted
 * in plaintext — only its SHA-256 hex digest is stored. All rotations preserve
 * the family_id so a detected reuse can revoke the entire chain.
 *
 * Why SecureRandom + SHA-256: avoids DB-side timing attacks on token lookup
 * and prevents an operator with read access from seeing live tokens.
 */
@Service
public class RefreshTokenService {

    private static final int TOKEN_BYTE_LENGTH = 32;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final JpaRefreshTokenRepository refreshTokenRepository;
    private final Clock clock;

    @Autowired(required = false)
    private com.atelie.ecommerce.application.service.notification.StaffNotificationService staffNotificationService;
    @Autowired(required = false)
    private com.atelie.ecommerce.application.service.notification.AlertDeduplicationService alertDeduplicationService;

    public RefreshTokenService(JpaRefreshTokenRepository refreshTokenRepository, Clock clock) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.clock = clock;
    }

    /**
     * Issues a brand-new refresh token (new family). Used at login.
     */
    @Transactional
    public IssuedRefreshToken issue(UUID userId, String appId, String userAgent, String ipAddress, Duration duration) {
        UUID familyId = UUID.randomUUID();
        return persistNew(userId, familyId, appId, userAgent, ipAddress, duration).issued();
    }

    /**
     * Validates an opaque refresh token and rotates it: marks the current row
     * as revoked, links replaced_by, and persists a new row in the same
     * family. If the supplied token was already revoked (reuse), the whole
     * family is revoked and UnauthorizedException is thrown.
     */
    @Transactional
    public IssuedRefreshToken rotate(String rawToken, String userAgent, String ipAddress, Duration duration) {
        RefreshTokenEntity current = requireActiveOrDetectReuse(rawToken);

        LocalDateTime currentTime = LocalDateTime.now(clock);
        PersistedToken persisted = persistNew(current.getUserId(), current.getFamilyId(), current.getAppId(),
                userAgent, ipAddress, duration);

        current.setRevokedAt(currentTime);
        current.setReplacedById(persisted.entity().getId());
        refreshTokenRepository.save(current);

        return persisted.issued();
    }

    /**
     * Revokes a single refresh token (typical logout flow). No-op if the
     * token does not exist — avoids leaking existence to an attacker probing
     * the endpoint.
     */
    @Transactional
    public void revoke(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            return;
        }
        Optional<RefreshTokenEntity> located = refreshTokenRepository.findByTokenHash(hashToken(rawToken));
        if (located.isEmpty()) {
            return;
        }
        RefreshTokenEntity entity = located.get();
        if (entity.getRevokedAt() != null) {
            return;
        }
        entity.setRevokedAt(LocalDateTime.now(clock));
        refreshTokenRepository.save(entity);
    }

    /**
     * Force-revokes every active token in a family. Used both internally on
     * reuse detection and externally by admin tooling.
     */
    @Transactional
    public int revokeFamily(UUID familyId) {
        return refreshTokenRepository.revokeFamily(familyId, LocalDateTime.now(clock));
    }

    /**
     * Hard-deletes refresh tokens that expired before {@code cutoff}. Intended
     * for a scheduled job; the cutoff lets the caller keep a grace window for
     * forensic inspection.
     */
    @Transactional
    public int cleanupExpired(LocalDateTime cutoff) {
        return refreshTokenRepository.deleteAllByExpiresAtBefore(cutoff);
    }

    /**
     * SHA-256 hex digest of the supplied raw token. Exposed as a static
     * helper so tests can produce the same hash the service writes.
     */
    public static String hashToken(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = digest.digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return toHex(hashBytes);
        } catch (NoSuchAlgorithmException error) {
            throw new IllegalStateException("SHA-256 unavailable", error);
        }
    }

    private RefreshTokenEntity requireActiveOrDetectReuse(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new UnauthorizedException("Refresh token missing.");
        }
        String tokenHash = hashToken(rawToken);
        RefreshTokenEntity entity = refreshTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new UnauthorizedException("Invalid refresh token."));

        LocalDateTime currentTime = LocalDateTime.now(clock);
        if (entity.getRevokedAt() != null) {
            // Reuse of a revoked token: the legitimate user already rotated
            // past this token. Treat as compromise and burn the whole chain.
            refreshTokenRepository.revokeFamily(entity.getFamilyId(), currentTime);
            sendTokenReuseAlert(entity.getUserId(), "Refresh token reuse detected.");
            throw new UnauthorizedException("Refresh token reuse detected.");
        }
        if (!entity.getExpiresAt().isAfter(currentTime)) {
            throw new UnauthorizedException("Refresh token expired.");
        }
        return entity;
    }

    private PersistedToken persistNew(UUID userId, UUID familyId, String appId, String userAgent,
            String ipAddress, Duration duration) {
        String rawToken = generateRawToken();
        String tokenHash = hashToken(rawToken);
        LocalDateTime currentTime = LocalDateTime.now(clock);
        LocalDateTime expiresAt = currentTime.plus(duration);

        RefreshTokenEntity entity = new RefreshTokenEntity();
        entity.setId(UUID.randomUUID());
        entity.setUserId(userId);
        entity.setFamilyId(familyId);
        entity.setTokenHash(tokenHash);
        entity.setAppId(appId);
        entity.setCreatedAt(currentTime);
        entity.setExpiresAt(expiresAt);
        entity.setUserAgent(userAgent);
        entity.setIpAddress(ipAddress);

        RefreshTokenEntity saved = refreshTokenRepository.save(entity);
        return new PersistedToken(saved, new IssuedRefreshToken(rawToken, familyId, expiresAt, userId, appId));
    }

    private record PersistedToken(RefreshTokenEntity entity, IssuedRefreshToken issued) {
    }

    private static String generateRawToken() {
        byte[] randomBytes = new byte[TOKEN_BYTE_LENGTH];
        SECURE_RANDOM.nextBytes(randomBytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);
    }

    private void sendTokenReuseAlert(UUID userId, String reason) {
        if (staffNotificationService == null || alertDeduplicationService == null) {
            return;
        }
        String alertKey = "SECURITY_TOKEN_REUSE:" + (userId == null ? "NA" : userId.toString());
        if (!alertDeduplicationService.shouldSend(alertKey, com.atelie.ecommerce.application.service.notification.AlertDeduplicationService.P1_WINDOW,
                System.currentTimeMillis())) {
            return;
        }
        try {
            java.util.Map<String, Object> context = new java.util.HashMap<>();
            context.put("user_id", userId == null ? "" : userId.toString());
            context.put("reason", reason == null ? "" : reason);
            staffNotificationService.notifyStaff(
                    com.atelie.ecommerce.domain.notification.model.StaffNotificationType.SECURITY_TOKEN_REUSE, context);
        } catch (Exception ignored) {
        }
    }

    private static String toHex(byte[] bytes) {
        StringBuilder builder = new StringBuilder(bytes.length * 2);
        for (byte singleByte : bytes) {
            builder.append(String.format("%02x", singleByte));
        }
        return builder.toString();
    }
}

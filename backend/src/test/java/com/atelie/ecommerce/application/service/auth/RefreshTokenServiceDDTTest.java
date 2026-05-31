package com.atelie.ecommerce.application.service.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.atelie.ecommerce.application.dto.auth.IssuedRefreshToken;
import com.atelie.ecommerce.domain.exception.UnauthorizedException;
import com.atelie.ecommerce.infrastructure.persistence.auth.JpaRefreshTokenRepository;
import com.atelie.ecommerce.infrastructure.persistence.auth.entity.RefreshTokenEntity;

/**
 * DDT for RefreshTokenService — covers issue / rotate / revoke / reuse
 * detection / cleanup, plus security invariants (forged token, expired token,
 * stolen token family revocation).
 *
 * Scenario id legend: T## = happy path, BV## = boundary value, SEC## = security.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("DDT: RefreshTokenService (rotation, reuse detection, security)")
class RefreshTokenServiceDDTTest {

    private static final Duration REFRESH_TOKEN_TTL = Duration.ofDays(30);
    private static final String STORE_APP_ID = "store";
    private static final String USER_AGENT = "Mozilla/5.0 (Test)";
    private static final String IP_ADDRESS = "127.0.0.1";

    private static final LocalDateTime FIXED_NOW = LocalDateTime.of(2026, 5, 29, 10, 0, 0);

    @Mock
    private JpaRefreshTokenRepository refreshTokenRepository;

    private RefreshTokenService refreshTokenService;

    @BeforeEach
    void setUp() {
        Clock fixedClock = Clock.fixed(FIXED_NOW.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
        refreshTokenService = new RefreshTokenService(refreshTokenRepository, fixedClock);
    }

    // ---------------------------------------------------------------------
    // T## — Happy path
    // ---------------------------------------------------------------------
    @Nested
    @DisplayName("Happy path (issue / rotate / revoke)")
    class HappyPath {

        @Test
        @DisplayName("T01: issue persists hashed token and returns opaque raw value")
        void issuePersistsHashedTokenAndReturnsOpaqueRawValue() {
            UUID userId = UUID.randomUUID();
            when(refreshTokenRepository.save(any(RefreshTokenEntity.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));

            IssuedRefreshToken result = refreshTokenService.issue(userId, STORE_APP_ID, USER_AGENT, IP_ADDRESS,
                    REFRESH_TOKEN_TTL);

            assertNotNull(result);
            assertNotNull(result.rawToken());
            assertTrue(result.rawToken().length() >= 32, "Token must be cryptographically long");
            assertEquals(FIXED_NOW.plus(REFRESH_TOKEN_TTL), result.expiresAt());

            ArgumentCaptor<RefreshTokenEntity> captor = ArgumentCaptor.forClass(RefreshTokenEntity.class);
            verify(refreshTokenRepository).save(captor.capture());
            RefreshTokenEntity persisted = captor.getValue();
            assertEquals(userId, persisted.getUserId());
            assertEquals(STORE_APP_ID, persisted.getAppId());
            assertNotEquals(result.rawToken(), persisted.getTokenHash(),
                    "Persisted hash must differ from raw token (no plaintext)");
            assertNotNull(persisted.getFamilyId());
            assertNull(persisted.getRevokedAt());
        }

        @Test
        @DisplayName("T02: rotate produces a new token, marks old as revoked and links replaced_by")
        void rotateProducesNewTokenAndRevokesPreviousLinkingReplacedBy() {
            UUID userId = UUID.randomUUID();
            UUID familyId = UUID.randomUUID();
            String rawToken = "a".repeat(43);
            String tokenHash = RefreshTokenService.hashToken(rawToken);

            RefreshTokenEntity existing = buildEntity(userId, familyId, tokenHash, FIXED_NOW.plusDays(20), null);
            when(refreshTokenRepository.findByTokenHash(tokenHash)).thenReturn(Optional.of(existing));
            when(refreshTokenRepository.save(any(RefreshTokenEntity.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));

            IssuedRefreshToken rotated = refreshTokenService.rotate(rawToken, USER_AGENT, IP_ADDRESS,
                    REFRESH_TOKEN_TTL);

            assertNotNull(rotated.rawToken());
            assertNotEquals(rawToken, rotated.rawToken(), "Rotation must return a fresh raw token");

            ArgumentCaptor<RefreshTokenEntity> captor = ArgumentCaptor.forClass(RefreshTokenEntity.class);
            verify(refreshTokenRepository, times(2)).save(captor.capture());

            List<RefreshTokenEntity> persisted = captor.getAllValues();
            RefreshTokenEntity newRow = persisted.stream().filter(row -> row.getRevokedAt() == null).findFirst()
                    .orElseThrow();
            RefreshTokenEntity oldRow = persisted.stream().filter(row -> row.getRevokedAt() != null).findFirst()
                    .orElseThrow();

            assertEquals(familyId, newRow.getFamilyId(), "Rotation keeps the same family");
            assertEquals(userId, newRow.getUserId());
            assertNotNull(oldRow.getReplacedById(), "Old row must link to the replacement");
            assertEquals(FIXED_NOW, oldRow.getRevokedAt());
        }

        @Test
        @DisplayName("T03: revoke marks an active token as revoked")
        void revokeMarksActiveTokenAsRevoked() {
            UUID userId = UUID.randomUUID();
            String rawToken = "b".repeat(43);
            String tokenHash = RefreshTokenService.hashToken(rawToken);

            RefreshTokenEntity entity = buildEntity(userId, UUID.randomUUID(), tokenHash,
                    FIXED_NOW.plusDays(10), null);
            when(refreshTokenRepository.findByTokenHash(tokenHash)).thenReturn(Optional.of(entity));

            refreshTokenService.revoke(rawToken);

            assertEquals(FIXED_NOW, entity.getRevokedAt());
            verify(refreshTokenRepository).save(entity);
        }

        @Test
        @DisplayName("T04: revoke on a non-existent token is a no-op (does not leak existence)")
        void revokeOnNonExistentTokenIsNoOp() {
            when(refreshTokenRepository.findByTokenHash(anyString())).thenReturn(Optional.empty());

            refreshTokenService.revoke("ghost-token");

            verify(refreshTokenRepository, never()).save(any(RefreshTokenEntity.class));
        }
    }

    // ---------------------------------------------------------------------
    // BV## — Boundary values (TTL, expiration edge)
    // ---------------------------------------------------------------------
    @Nested
    @DisplayName("Boundary values")
    class BoundaryValues {

        @Test
        @DisplayName("BV01: rotate with token expired by 1ms throws UnauthorizedException")
        void rotateRejectsExpiredTokenByOneMillisecond() {
            String rawToken = "c".repeat(43);
            String tokenHash = RefreshTokenService.hashToken(rawToken);
            RefreshTokenEntity entity = buildEntity(UUID.randomUUID(), UUID.randomUUID(), tokenHash,
                    FIXED_NOW.minusNanos(1_000_000), null);
            when(refreshTokenRepository.findByTokenHash(tokenHash)).thenReturn(Optional.of(entity));

            assertThrows(UnauthorizedException.class,
                    () -> refreshTokenService.rotate(rawToken, USER_AGENT, IP_ADDRESS, REFRESH_TOKEN_TTL));
            verify(refreshTokenRepository, never()).save(any(RefreshTokenEntity.class));
        }

        @Test
        @DisplayName("BV02: rotate exactly at the expiration instant throws UnauthorizedException")
        void rotateAtExactExpirationInstantThrows() {
            String rawToken = "d".repeat(43);
            String tokenHash = RefreshTokenService.hashToken(rawToken);
            RefreshTokenEntity entity = buildEntity(UUID.randomUUID(), UUID.randomUUID(), tokenHash, FIXED_NOW,
                    null);
            when(refreshTokenRepository.findByTokenHash(tokenHash)).thenReturn(Optional.of(entity));

            assertThrows(UnauthorizedException.class,
                    () -> refreshTokenService.rotate(rawToken, USER_AGENT, IP_ADDRESS, REFRESH_TOKEN_TTL));
        }

        @Test
        @DisplayName("BV03: cleanupExpired removes rows whose expires_at is strictly before cutoff")
        void cleanupExpiredRemovesStrictlyExpiredRows() {
            LocalDateTime cutoff = FIXED_NOW.minusDays(30);
            when(refreshTokenRepository.deleteAllByExpiresAtBefore(cutoff)).thenReturn(7);

            int removed = refreshTokenService.cleanupExpired(cutoff);

            assertEquals(7, removed);
            verify(refreshTokenRepository).deleteAllByExpiresAtBefore(cutoff);
        }
    }

    // ---------------------------------------------------------------------
    // SEC## — Security invariants
    // ---------------------------------------------------------------------
    @Nested
    @DisplayName("Security invariants")
    class SecurityInvariants {

        @Test
        @DisplayName("SEC01: reused refresh token triggers revocation of the whole family")
        void reusedRefreshTokenTriggersFamilyRevocation() {
            UUID userId = UUID.randomUUID();
            UUID familyId = UUID.randomUUID();
            String rawToken = "e".repeat(43);
            String tokenHash = RefreshTokenService.hashToken(rawToken);

            RefreshTokenEntity revoked = buildEntity(userId, familyId, tokenHash, FIXED_NOW.plusDays(10),
                    FIXED_NOW.minusMinutes(5));
            when(refreshTokenRepository.findByTokenHash(tokenHash)).thenReturn(Optional.of(revoked));

            assertThrows(UnauthorizedException.class,
                    () -> refreshTokenService.rotate(rawToken, USER_AGENT, IP_ADDRESS, REFRESH_TOKEN_TTL));

            verify(refreshTokenRepository).revokeFamily(familyId, FIXED_NOW);
        }

        @Test
        @DisplayName("SEC02: forged token (no matching hash) throws UnauthorizedException without DB side effects")
        void forgedTokenThrowsWithoutSideEffects() {
            when(refreshTokenRepository.findByTokenHash(anyString())).thenReturn(Optional.empty());

            assertThrows(UnauthorizedException.class,
                    () -> refreshTokenService.rotate("forged-token-payload-XXXX", USER_AGENT, IP_ADDRESS,
                            REFRESH_TOKEN_TTL));

            verify(refreshTokenRepository, never()).save(any(RefreshTokenEntity.class));
            verify(refreshTokenRepository, never()).revokeFamily(any(UUID.class), any(LocalDateTime.class));
        }

        @Test
        @DisplayName("SEC03: null or blank raw token is rejected before touching the DB")
        void nullOrBlankTokenIsRejectedBeforeDb() {
            assertThrows(UnauthorizedException.class,
                    () -> refreshTokenService.rotate(null, USER_AGENT, IP_ADDRESS, REFRESH_TOKEN_TTL));
            assertThrows(UnauthorizedException.class,
                    () -> refreshTokenService.rotate("   ", USER_AGENT, IP_ADDRESS, REFRESH_TOKEN_TTL));

            verify(refreshTokenRepository, never()).findByTokenHash(anyString());
        }

        @Test
        @DisplayName("SEC04: revokeFamily called directly revokes all active tokens of the family")
        void revokeFamilyRevokesAllActiveTokens() {
            UUID familyId = UUID.randomUUID();
            when(refreshTokenRepository.revokeFamily(familyId, FIXED_NOW)).thenReturn(3);

            int revokedCount = refreshTokenService.revokeFamily(familyId);

            assertEquals(3, revokedCount);
            verify(refreshTokenRepository).revokeFamily(familyId, FIXED_NOW);
        }

        @Test
        @DisplayName("SEC05: hashing is deterministic and non-reversible (different inputs → different hashes)")
        void hashingIsDeterministicAndNonReversible() {
            String hashA = RefreshTokenService.hashToken("token-A");
            String hashAAgain = RefreshTokenService.hashToken("token-A");
            String hashB = RefreshTokenService.hashToken("token-B");

            assertEquals(hashA, hashAAgain);
            assertNotEquals(hashA, hashB);
            assertEquals(64, hashA.length(), "SHA-256 hex digest is 64 chars");
            assertFalse(hashA.contains("token-A"), "Hash must not contain plaintext");
        }
    }

    // ---------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------
    private static RefreshTokenEntity buildEntity(UUID userId, UUID familyId, String tokenHash,
            LocalDateTime expiresAt, LocalDateTime revokedAt) {
        RefreshTokenEntity entity = new RefreshTokenEntity();
        entity.setId(UUID.randomUUID());
        entity.setUserId(userId);
        entity.setFamilyId(familyId);
        entity.setTokenHash(tokenHash);
        entity.setAppId(STORE_APP_ID);
        entity.setCreatedAt(Instant.now().atZone(ZoneOffset.UTC).toLocalDateTime());
        entity.setExpiresAt(expiresAt);
        entity.setRevokedAt(revokedAt);
        entity.setUserAgent(USER_AGENT);
        entity.setIpAddress(IP_ADDRESS);
        return entity;
    }
}

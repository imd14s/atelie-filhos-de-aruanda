package com.atelie.ecommerce.infrastructure.persistence.auth;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.infrastructure.persistence.auth.entity.RefreshTokenEntity;

@Repository
public interface JpaRefreshTokenRepository extends JpaRepository<RefreshTokenEntity, UUID> {

    Optional<RefreshTokenEntity> findByTokenHash(String tokenHash);

    @Modifying
    @Transactional
    @Query("UPDATE RefreshTokenEntity entity SET entity.revokedAt = :currentTime "
            + "WHERE entity.familyId = :familyId AND entity.revokedAt IS NULL")
    int revokeFamily(@Param("familyId") UUID familyId, @Param("currentTime") LocalDateTime currentTime);

    @Modifying
    @Transactional
    @Query("UPDATE RefreshTokenEntity entity SET entity.revokedAt = :currentTime "
            + "WHERE entity.userId = :userId AND entity.revokedAt IS NULL")
    int revokeAllByUserId(@Param("userId") UUID userId, @Param("currentTime") LocalDateTime currentTime);

    @Modifying
    @Transactional
    @Query("DELETE FROM RefreshTokenEntity entity WHERE entity.expiresAt < :cutoff")
    int deleteAllByExpiresAtBefore(@Param("cutoff") LocalDateTime cutoff);
}

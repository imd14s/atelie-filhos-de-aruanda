package com.atelie.ecommerce.infrastructure.persistence.auth;

import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface JpaUserRepository extends JpaRepository<UserEntity, UUID> {
    Optional<UserEntity> findByEmail(String email);

    boolean existsByEmail(String email);

    Optional<UserEntity> findByResetPasswordToken(String token);

    long countByRole(String role);

    long countByRoleAndEmailVerifiedTrue(String role);

    org.springframework.data.domain.Page<UserEntity> findByRole(String role, org.springframework.data.domain.Pageable pageable);

    org.springframework.data.domain.Page<UserEntity> findByRoleAndNameContainingIgnoreCase(String role, String name, org.springframework.data.domain.Pageable pageable);

    org.springframework.data.domain.Page<UserEntity> findByNameContainingIgnoreCase(String name, org.springframework.data.domain.Pageable pageable);
}

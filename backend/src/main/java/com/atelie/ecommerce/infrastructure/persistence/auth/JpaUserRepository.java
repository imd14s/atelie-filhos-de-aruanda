package com.atelie.ecommerce.infrastructure.persistence.auth;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;

@Repository
public interface JpaUserRepository extends JpaRepository<UserEntity, UUID> {
Optional<UserEntity> findByEmail(String email);

boolean existsByEmail(String email);

Optional<UserEntity> findByResetPasswordToken(String token);

long countByRole(String role);

long countByRole(com.atelie.ecommerce.domain.auth.model.Role role);

long countByRoleAndEmailVerifiedTrue(String role);

Page<UserEntity> findByRole(String role, Pageable pageable);

Page<UserEntity> findByRoleAndNameContainingIgnoreCase(String role, String name, Pageable pageable);

Page<UserEntity> findByNameContainingIgnoreCase(String name, Pageable pageable);

Optional<UserEntity> findByDocument(String document);

Optional<UserEntity> findByDocumentTypeAndDocument(String documentType, String document);

List<UserEntity> findByDocumentContaining(String document);

List<UserEntity> findByDocumentType(String documentType);

Page<UserEntity> findByActive(Boolean active, Pageable pageable);

Page<UserEntity> findByRoleAndActive(String role, Boolean active, Pageable pageable);

@Query("SELECT u FROM UserEntity u ORDER BY u.createdAt ASC")
Page<UserEntity> findAllOrderByCreatedAtAsc(Pageable pageable);

@Query("SELECT u FROM UserEntity u ORDER BY u.createdAt DESC")
Page<UserEntity> findAllOrderByCreatedAtDesc(Pageable pageable);

@Query("SELECT u FROM UserEntity u ORDER BY u.updatedAt ASC")
Page<UserEntity> findAllOrderByUpdatedAtAsc(Pageable pageable);

@Query("SELECT u FROM UserEntity u ORDER BY u.updatedAt DESC")
Page<UserEntity> findAllOrderByUpdatedAtDesc(Pageable pageable);

@Query("SELECT u FROM UserEntity u WHERE u.role = :role ORDER BY u.createdAt ASC")
Page<UserEntity> findByRoleOrderByCreatedAtAsc(@Param("role") String role, Pageable pageable);

@Query("SELECT u FROM UserEntity u WHERE u.role = :role ORDER BY u.createdAt DESC")
Page<UserEntity> findByRoleOrderByCreatedAtDesc(@Param("role") String role, Pageable pageable);

long countByActive(Boolean active);

long countByRoleAndActive(String role, Boolean active);
}

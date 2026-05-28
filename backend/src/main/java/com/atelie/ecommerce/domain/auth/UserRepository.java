package com.atelie.ecommerce.domain.auth;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.atelie.ecommerce.domain.auth.model.User;

public interface UserRepository {
Optional<User> findByEmail(String email);

boolean existsByEmail(String email);

Optional<User> findByResetPasswordToken(String token);

long countByRole(String role);

long countByRole(com.atelie.ecommerce.domain.auth.model.Role role);

long countByRoleAndEmailVerifiedTrue(String role);

User save(User user);

List<User> findAll();

Page<User> findAll(Pageable pageable);

Optional<User> findById(UUID identifier);

boolean existsById(UUID identifier);

void deleteById(UUID identifier);

void delete(User user);

Page<User> findByRole(com.atelie.ecommerce.domain.auth.model.Role role, Pageable pageable);

Page<User> findByRoleAndNameContainingIgnoreCase(com.atelie.ecommerce.domain.auth.model.Role role, String name,
Pageable pageable);

Page<User> findByNameContainingIgnoreCase(String name, Pageable pageable);

Optional<User> findByDocument(String document);

Optional<User> findByDocumentTypeAndDocument(String documentType, String document);

List<User> findByDocumentContaining(String document);

List<User> findByDocumentType(String documentType);

Page<User> findByActive(Boolean active, Pageable pageable);

Page<User> findByRoleAndActive(com.atelie.ecommerce.domain.auth.model.Role role, Boolean active, Pageable pageable);

Page<User> findAllOrderByCreatedAtAsc(Pageable pageable);

Page<User> findAllOrderByCreatedAtDesc(Pageable pageable);

Page<User> findAllOrderByUpdatedAtAsc(Pageable pageable);

Page<User> findAllOrderByUpdatedAtDesc(Pageable pageable);

Page<User> findByRoleOrderByCreatedAtAsc(com.atelie.ecommerce.domain.auth.model.Role role, Pageable pageable);

Page<User> findByRoleOrderByCreatedAtDesc(com.atelie.ecommerce.domain.auth.model.Role role, Pageable pageable);

long countByActive(Boolean active);

long countByRoleAndActive(com.atelie.ecommerce.domain.auth.model.Role role, Boolean active);
}

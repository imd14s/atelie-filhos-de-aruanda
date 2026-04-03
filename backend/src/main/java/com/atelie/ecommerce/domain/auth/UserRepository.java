package com.atelie.ecommerce.domain.auth;

import com.atelie.ecommerce.domain.auth.model.User;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository {
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);
    Optional<User> findByResetPasswordToken(String token);
    long countByRole(String role);
    long countByRoleAndEmailVerifiedTrue(String role);
    User save(User user);
    java.util.List<User> findAll();
    Page<User> findAll(Pageable pageable);
    Optional<User> findById(UUID id);
    boolean existsById(UUID id);
    void deleteById(UUID id);
    void delete(User user);
}

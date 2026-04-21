package com.atelie.ecommerce.domain.auth;

import java.util.Optional;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.atelie.ecommerce.domain.auth.model.User;

public interface UserRepository {
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);
    Optional<User> findByResetPasswordToken(String token);
    long countByRole(String role);
    long countByRoleAndEmailVerifiedTrue(String role);
    User save(User user);
    List<User> findAll();
    Page<User> findAll(Pageable pageable);
    Optional<User> findById(UUID id);
    boolean existsById(UUID id);
    void deleteById(UUID id);
    void delete(User user);
    
    Page<User> findByRole(com.atelie.ecommerce.domain.auth.model.Role role, Pageable pageable);
    Page<User> findByRoleAndNameContainingIgnoreCase(com.atelie.ecommerce.domain.auth.model.Role role, String name, Pageable pageable);
    Page<User> findByNameContainingIgnoreCase(String name, Pageable pageable);
}

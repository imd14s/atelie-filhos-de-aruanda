package com.atelie.ecommerce.infrastructure.persistence.auth;


import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;
import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.auth.model.Role;
import com.atelie.ecommerce.domain.auth.model.User;
import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;
@Component
public class JpaUserRepositoryAdapter implements UserRepository {

    private final JpaUserRepository jpaUserRepository;

    public JpaUserRepositoryAdapter(JpaUserRepository jpaUserRepository) {
        this.jpaUserRepository = jpaUserRepository;
    }

    @Override
    public Optional<User> findByEmail(String email) {
        return jpaUserRepository.findByEmail(email).map(this::toDomain);
    }

    @Override
    public boolean existsByEmail(String email) {
        return jpaUserRepository.existsByEmail(email);
    }

    @Override
    public Optional<User> findByResetPasswordToken(String token) {
        return jpaUserRepository.findByResetPasswordToken(token).map(this::toDomain);
    }

    @Override
    public long countByRole(String role) {
        return jpaUserRepository.countByRole(role);
    }

    @Override
    public long countByRoleAndEmailVerifiedTrue(String role) {
        return jpaUserRepository.countByRoleAndEmailVerifiedTrue(role);
    }

    @Override
    public User save(User user) {
        UserEntity entity = toEntity(user);
        UserEntity saved = jpaUserRepository.save(entity);
        return toDomain(saved);
    }

    @Override
    public Optional<User> findById(UUID userId) {
        return jpaUserRepository.findById(userId).map(this::toDomain);
    }

    @Override
    public boolean existsById(UUID userId) {
        return jpaUserRepository.existsById(userId);
    }

    @Override
    public void deleteById(UUID userId) {
        jpaUserRepository.deleteById(userId);
    }

    @Override
    public void delete(User user) {
        jpaUserRepository.delete(toEntity(user));
    }

    @Override
    public Page<User> findAll(Pageable pageable) {
        return jpaUserRepository.findAll(pageable).map(this::toDomain);
    }

    @Override
    public java.util.List<User> findAll() {
        return jpaUserRepository.findAll().stream()
                .map(this::toDomain)
                .collect(java.util.stream.Collectors.toList());
    }

	@Override
	public Page<User> findByRole(Role role, Pageable pageable) {
		return jpaUserRepository.findByRole(role.name(), pageable).map(this::toDomain);
	}

	@Override
	public Page<User> findByRoleAndNameContainingIgnoreCase(Role role, String name, Pageable pageable) {
		return jpaUserRepository.findByRoleAndNameContainingIgnoreCase(role.name(), name, pageable).map(this::toDomain);
	}

    @Override
    public Page<User> findByNameContainingIgnoreCase(String name, Pageable pageable) {
        return jpaUserRepository.findByNameContainingIgnoreCase(name, pageable).map(this::toDomain);
    }

    private User toDomain(UserEntity entity) {
        if (entity == null) return null;
        return User.builder()
                .id(entity.getId())
                .name(entity.getName())
                .email(entity.getEmail())
                .password(entity.getPassword())
                .role(entity.getRole() != null ? Role.valueOf(entity.getRole()) : null)
                .emailVerified(entity.getEmailVerified())
                .verificationCode(entity.getVerificationCode())
                .resetPasswordToken(entity.getResetPasswordToken())
                .resetPasswordExpiresAt(entity.getResetPasswordExpiresAt())
                .createdAt(entity.getCreatedAt())
                .active(entity.getActive())
                .updatedAt(entity.getUpdatedAt())
                .mpCustomerId(entity.getMpCustomerId())
                .subscribedNewsletter(entity.getSubscribedNewsletter())
                .photoUrl(entity.getPhotoUrl())
                .googleId(entity.getGoogleId())
                .cellphone(entity.getCellphone())
                .document(entity.getDocument())
                .documentType(entity.getDocumentType())
                .birthDate(entity.getBirthDate())
                .gender(entity.getGender())
                .verificationSentAt(entity.getVerificationSentAt())
                .build();
    }

    private UserEntity toEntity(User user) {
        if (user == null) return null;
        UserEntity entity = new UserEntity();
        entity.setId(user.getId());
        entity.setName(user.getName());
        entity.setEmail(user.getEmail());
        entity.setPassword(user.getPassword());
        entity.setRole(user.getRole() != null ? user.getRole().name() : null);
        entity.setEmailVerified(user.getEmailVerified());
        entity.setVerificationCode(user.getVerificationCode());
        entity.setResetPasswordToken(user.getResetPasswordToken());
        entity.setResetPasswordExpiresAt(user.getResetPasswordExpiresAt());
        entity.setCreatedAt(user.getCreatedAt());
        entity.setActive(user.getActive());
        entity.setUpdatedAt(user.getUpdatedAt());
        entity.setMpCustomerId(user.getMpCustomerId());
        entity.setSubscribedNewsletter(user.getSubscribedNewsletter());
        entity.setPhotoUrl(user.getPhotoUrl());
        entity.setBirthDate(user.getBirthDate());
        entity.setGender(user.getGender());
        entity.setCellphone(user.getCellphone());
        entity.setDocument(user.getDocument());
        entity.setDocumentType(user.getDocumentType());
        entity.setVerificationSentAt(user.getVerificationSentAt());
        return entity;
    }

    public UserEntity findByIdAsEntity(UUID userId) {
        return jpaUserRepository.findById(userId).orElse(null);
    }
}

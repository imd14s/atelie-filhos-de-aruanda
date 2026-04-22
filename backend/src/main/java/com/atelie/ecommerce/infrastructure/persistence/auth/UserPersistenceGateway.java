package com.atelie.ecommerce.infrastructure.persistence.auth;


import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import com.atelie.ecommerce.domain.auth.gateway.UserGateway;
import com.atelie.ecommerce.domain.auth.model.User;
import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;
import com.atelie.ecommerce.infrastructure.persistence.auth.mapper.UserPersistenceMapper;
import lombok.RequiredArgsConstructor;
/**
 * Implementação SQL/JPA do Gateway de Usuários.
 * Desacopla a lógica de negócio da infraestrutura de banco de dados.
 */
@Component
@RequiredArgsConstructor
public class UserPersistenceGateway implements UserGateway {

    private final JpaUserRepository repository;
    private final UserPersistenceMapper mapper;

    @Override
    public Optional<User> findByEmail(String email) {
        return repository.findByEmail(email).map(mapper::toDomain);
    }

    @Override
    public Optional<User> findById(UUID userId) {
        return repository.findById(userId).map(mapper::toDomain);
    }

    @Override
    public User save(User user) {
        UserEntity entity = mapper.toEntity(user);
        return mapper.toDomain(repository.save(entity));
    }

    @Override
    public List<User> findAll() {
        return repository.findAll().stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public void delete(User user) {
        repository.deleteById(user.getId());
    }

    @Override
    public long countByRole(String role) {
        return repository.countByRole(role);
    }

    @Override
    public long countByRoleAndEmailVerifiedTrue(String role) {
        return repository.countByRoleAndEmailVerifiedTrue(role);
    }

    // --- Métodos de Transição (Uso Temporário) ---

    @Override
    public UserEntity findEntityById(UUID userId) {
        return repository.findById(userId).orElse(null);
    }

    @Override
    public Optional<UserEntity> findEntityByEmail(String email) {
        return repository.findByEmail(email);
    }

    @Override
    public UserEntity save(UserEntity entity) {
        return repository.save(entity);
    }
}

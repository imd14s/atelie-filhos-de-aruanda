package com.atelie.ecommerce.domain.auth.gateway;

import java.util.Optional;
import java.util.UUID;

import com.atelie.ecommerce.domain.auth.model.User;

/**
 * Interface de Gateway para persistência e recuperação de Usuários.
 * Segue os princípios da Clean Architecture, desacoplando o domínio da infraestrutura.
 */
public interface UserGateway {

    /**
     * Busca um usuário pelo seu e-mail.
     * @param email E-mail do usuário.
     * @return Optional contendo o usuário se encontrado.
     */
    Optional<User> findByEmail(String email);

    /**
     * Busca um usuário pelo seu identificador único.
     * @param id UUID do usuário.
     * @return Optional contendo o usuário se encontrado.
     */
    Optional<User> findById(UUID id);

    /**
     * Salva ou atualiza um usuário.
     * @param user Modelo de domínio do usuário.
     * @return O usuário salvo.
     */
    User save(User user);

    /**
     * Retorna todos os usuários. Use com cautela.
     * @return Lista de usuários.
     */
    java.util.List<User> findAll();

    /**
     * Remove um usuário pelo modelo de domínio.
     * @param user Usuário a ser removido.
     */
    void delete(User user);

    long countByRole(String role);

    long countByRoleAndEmailVerifiedTrue(String role);

    /**
     * Busca a entidade JPA de usuário (uso temporário para transição).
     * TODO: Remover após refatoração completa.
     */
    com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity findEntityById(UUID id);

    /**
     * Busca a entidade JPA de usuário pelo e-mail (uso temporário para transição).
     * TODO: Remover após refatoração completa.
     */
    Optional<com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity> findEntityByEmail(String email);

    /**
     * Salva a entidade de infraestrutura.
     */
    com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity save(com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity entity);
}

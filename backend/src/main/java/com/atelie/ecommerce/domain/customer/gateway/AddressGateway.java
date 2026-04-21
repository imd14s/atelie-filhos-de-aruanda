package com.atelie.ecommerce.domain.customer.gateway;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.atelie.ecommerce.domain.customer.model.UserAddress;

/**
 * Porto (Port) para Gestão de Endereços de Clientes.
 */
public interface AddressGateway {

    /**
     * Busca todos os endereços de um usuário específico.
     */
    List<UserAddress> findByUserId(UUID userId);

    /**
     * Busca um endereço específico pelo seu ID.
     */
    Optional<UserAddress> findById(UUID addressId);

    /**
     * Salva ou atualiza um endereço.
     */
    UserAddress save(UserAddress address);

    /**
     * Remove todos os endereços associados a um usuário.
     */
    void deleteByUserId(UUID userId);

    /**
     * Remove um endereço específico pelo seu ID.
     */
    void deleteById(UUID addressId);
}

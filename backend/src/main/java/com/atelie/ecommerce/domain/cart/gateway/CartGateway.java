package com.atelie.ecommerce.domain.cart.gateway;

import com.atelie.ecommerce.domain.cart.model.Cart;
import java.util.Optional;
import java.util.UUID;

/**
 * Porto (Port) para persistência do Carrinho.
 * Define o contrato para interagir com o armazenamento de dados do carrinho.
 */
public interface CartGateway {

    /**
     * Busca o carrinho de um usuário pelo seu ID único.
     */
    Optional<Cart> findByUserId(UUID userId);

    /**
     * Salva ou atualiza um carrinho.
     */
    Cart save(Cart cart);

    /**
     * Remove o carrinho associado a um usuário.
     */
    void deleteByUserId(UUID userId);
}

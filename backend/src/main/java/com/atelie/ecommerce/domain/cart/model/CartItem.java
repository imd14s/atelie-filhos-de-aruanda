package com.atelie.ecommerce.domain.cart.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Modelo de Domínio que representa um item no carrinho.
 * No Ateliê Filhos de Aruanda, o domínio carrega as informações essenciais 
 * para o negócio e para a visualização, desacoplando-se de Entidades JPA.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CartItem {
    private UUID id;
    private UUID cartId;
    private UUID productId;
    private UUID variantId;
    private String productName;
    private BigDecimal price; // Adicionado para suportar visualização desacoplada
    private String imageUrl; // Adicionado para suportar visualização desacoplada
    private Integer quantity;
    private LocalDateTime addedAt;
}

package com.atelie.ecommerce.application.dto.cart;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;




public record CartSyncRequest(
    @NotNull(message = "Lista de itens é obrigatória")
    @Valid
    List<CartItemSyncRequestDTO> items
) {}
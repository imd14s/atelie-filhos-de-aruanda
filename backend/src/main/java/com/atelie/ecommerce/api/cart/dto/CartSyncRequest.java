package com.atelie.ecommerce.api.cart.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record CartSyncRequest(
    @NotNull(message = "Lista de itens é obrigatória")
    @Valid
    List<CartItemSyncRequestDTO> items
) {}
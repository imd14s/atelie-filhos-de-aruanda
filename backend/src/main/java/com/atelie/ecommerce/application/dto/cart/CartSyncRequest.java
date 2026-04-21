package com.atelie.ecommerce.application.dto.cart;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;




public record CartSyncRequest(
    @NotNull(message = "Lista de itens é obrigatória")
    @Valid
    List<CartItemSyncRequestDTO> items
) {}
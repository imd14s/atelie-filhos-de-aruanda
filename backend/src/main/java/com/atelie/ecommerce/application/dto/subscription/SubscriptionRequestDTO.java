package com.atelie.ecommerce.application.dto.subscription;

import java.util.List;
import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;




public record SubscriptionRequestDTO(
        @NotNull(message = "Plano é obrigatório")
        UUID planId,
        
        @NotBlank(message = "Frequência é obrigatória")
        String frequency,
        
        @NotBlank(message = "Token do cartão é obrigatório")
        String cardToken,
        
        UUID shippingAddressId,
        
        Boolean useDynamicAddress,
        
        List<SubscriptionItemRequestDTO> items) {
    
    public record SubscriptionItemRequestDTO(
            @NotNull(message = "Produto é obrigatório")
            UUID productId,
            
            @NotNull(message = "Quantidade é obrigatória")
            @Positive(message = "Quantidade deve ser positiva")
            Integer quantity) {
    }
}

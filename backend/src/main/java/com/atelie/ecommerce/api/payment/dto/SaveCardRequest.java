package com.atelie.ecommerce.api.payment.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * DTO para representar o token de cartão gerado pelo SDK do Mercado Pago.
 */
public record SaveCardRequest(
    @NotBlank(message = "O token do cartão é obrigatório")
    String token
) {}

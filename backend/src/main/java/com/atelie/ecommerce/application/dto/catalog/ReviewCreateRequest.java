package com.atelie.ecommerce.application.dto.catalog;

import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;




public record ReviewCreateRequest(
    @NotNull(message = "O ID do produto é obrigatório")
    UUID productId,

    @NotNull(message = "O ID do pedido é obrigatório")
    UUID orderId,

    @NotNull(message = "A nota é obrigatória")
    @Min(1) @Max(5)
    Integer rating,

    String comment,

    @Valid
    @Size(max = 3, message = "Máximo de 3 imagens por avaliação")
    List<ReviewMediaRequest> media
) {}
package com.atelie.ecommerce.application.dto.marketing;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;




public record CouponValidateRequest(
    @NotBlank(message = "Código do cupom é obrigatório") String code,
    @NotNull(message = "ID do usuário é obrigatório") UUID userId,
    @NotNull(message = "Total do carrinho é obrigatório") @DecimalMin(value = "0.01", message = "Total deve ser maior que zero") BigDecimal cartTotal,
    List<String> productIds
) {}

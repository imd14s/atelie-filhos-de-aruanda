package com.atelie.ecommerce.application.dto.marketing;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.List;



/**
 * DTO para solicitação de validação de cupom.
 */
public record CouponValidationRequest(
    @NotBlank(message = "Código do cupom é obrigatório")
    String code,
    
    @NotNull(message = "Total da compra é obrigatório")
    BigDecimal total,
    
    List<String> items
) {}

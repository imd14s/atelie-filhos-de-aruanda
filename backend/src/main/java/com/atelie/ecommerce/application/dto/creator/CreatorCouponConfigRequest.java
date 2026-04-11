package com.atelie.ecommerce.application.dto.creator;

import java.math.BigDecimal;

/**
 * DTO para configuração de cupom do creator.
 * Utilizado pelo admin para configurar desconto do cupom.
 */
public record CreatorCouponConfigRequest(
    BigDecimal discountPercentage,
    String couponCode,
    Integer usageLimit
) {}

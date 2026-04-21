package com.atelie.ecommerce.application.dto.affiliate;

import java.math.BigDecimal;



/**
 * DTO para configuração de cupom do affiliate.
 * Utilizado pelo admin para configurar desconto do cupom.
 */
public record AffiliateCouponConfigRequest(
    BigDecimal discountPercentage,
    String couponCode,
    Integer usageLimit
) {}

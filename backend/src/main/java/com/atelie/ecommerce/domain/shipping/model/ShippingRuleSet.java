package com.atelie.ecommerce.domain.shipping.model;

import java.math.BigDecimal;
import java.util.List;

/**
 * Regras de negócio de frete (ex: limite de gratuidade).
 */
public record ShippingRuleSet(
    BigDecimal freeShippingThreshold,
    List<String> allowedPostalCodes,
    boolean ignoreWeightOnFreeShipping,
    boolean active
) {}

package com.atelie.ecommerce.domain.shipping.model;


import java.math.BigDecimal;
public record ShippingOptionVO(
    String id,
    String name,
    BigDecimal price,
    Integer deliveryTime,
    boolean freeShipping,
    String providerCode
) {}

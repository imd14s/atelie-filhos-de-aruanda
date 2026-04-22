package com.atelie.ecommerce.domain.shipping.model;


import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
public record ShippingQuoteVO(
    String provider,
    boolean eligible,
    boolean freeShippingApplied,
    BigDecimal shippingCost,
    BigDecimal freeShippingThreshold,
    List<ShippingOptionVO> options
) {
    public ShippingQuoteVO {
        if (options == null) {
            options = new ArrayList<>();
        }
    }
}

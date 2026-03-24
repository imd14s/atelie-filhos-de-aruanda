package com.atelie.ecommerce.api.checkout.dto;

import java.math.BigDecimal;

public record CheckoutShippingRequest(
    String street,
    String number,
    String complement,
    String neighborhood,
    String city,
    String state,
    String zipCode,
    BigDecimal price,
    @com.fasterxml.jackson.annotation.JsonProperty("service") String serviceId
) {}

package com.atelie.ecommerce.application.dto.checkout;

import com.atelie.ecommerce.application.validator.ValidCEP;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.Objects;

public record CheckoutShippingRequest(
    @NotBlank(message = "{address.street.required}")
    String street,

    @NotBlank(message = "{address.number.required}")
    String number,

    String complement,

    @NotBlank(message = "{address.neighborhood.required}")
    String neighborhood,

    @NotBlank(message = "{address.city.required}")
    String city,

    @NotBlank(message = "{address.state.required}")
    @Size(min = 2, max = 2, message = "{address.state.size}")
    String state,

    @NotBlank(message = "{address.zipcode.required}")
    @ValidCEP(message = "{address.zipcode.invalid}")
    String zipCode,

    @NotNull(message = "{checkout.shipping.price.required}")
    BigDecimal price,

    @NotBlank(message = "{checkout.shipping.service.required}")
    @com.fasterxml.jackson.annotation.JsonProperty("service")
    String serviceId
) {
    public CheckoutShippingRequest {
        if (price == null) {
            price = BigDecimal.ZERO;
        }
    }
}

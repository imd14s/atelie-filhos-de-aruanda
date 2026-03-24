package com.atelie.ecommerce.api.customer.dto;

import java.util.UUID;

public record UserAddressResponse(
        UUID id,
        String label,
        String street,
        String number,
        String complement,
        String neighborhood,
        String city,
        String state,
        String zipCode,
        Boolean isDefault
) {}

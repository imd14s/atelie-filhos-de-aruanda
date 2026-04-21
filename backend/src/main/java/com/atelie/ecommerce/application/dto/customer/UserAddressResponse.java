package com.atelie.ecommerce.application.dto.customer;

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

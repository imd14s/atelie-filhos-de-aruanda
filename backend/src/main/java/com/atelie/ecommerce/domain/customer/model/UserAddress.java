package com.atelie.ecommerce.domain.customer.model;

import lombok.Builder;
import lombok.Data;
import java.util.UUID;

@Data
@Builder
public class UserAddress {
    private UUID id;
    private UUID userId;
    private String label;
    private String street;
    private String number;
    private String complement;
    private String neighborhood;
    private String city;
    private String state;
    private String zipCode;
    private Boolean isDefault;
}

package com.atelie.ecommerce.domain.customer.model;

import java.util.UUID;
import java.util.regex.Pattern;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserAddress {
    private static final Pattern ZIP_CODE_PATTERN = Pattern.compile("^\\d{5}-\\d{3}$");

    private UUID addressId;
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

    public static UserAddress create(UUID addressId, UUID userId, String label, String street, String number,
            String complement, String neighborhood, String city, String state, String zipCode, Boolean isDefault) {
        if (zipCode == null || !ZIP_CODE_PATTERN.matcher(zipCode).matches()) {
            throw new IllegalArgumentException("Invalid ZIP code format. Expected format: XXXXX-XXX");
        }
        return new UserAddress(addressId, userId, label, street, number, complement, neighborhood, city, state, zipCode,
                isDefault);
    }

    public void setZipCode(String zipCode) {
        if (zipCode == null || !ZIP_CODE_PATTERN.matcher(zipCode).matches()) {
            throw new IllegalArgumentException("Invalid ZIP code format. Expected format: XXXXX-XXX");
        }
        this.zipCode = zipCode;
    }

    // Compatibility getters/setters for legacy code
    public UUID getId() {
        return this.addressId;
    }

    public void setId(UUID identifier) {
        this.addressId = identifier;
    }
}

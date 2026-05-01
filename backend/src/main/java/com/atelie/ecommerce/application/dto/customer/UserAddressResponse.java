package com.atelie.ecommerce.application.dto.customer;

import java.util.UUID;

public record UserAddressResponse(UUID id, String label, String street, String number, String complement,
		String neighborhood, String city, String state, String zipCode, Boolean isDefault) {

    public UUID getId() { return id; }
    public String getLabel() { return label; }
    public String getStreet() { return street; }
    public String getNumber() { return number; }
    public String getComplement() { return complement; }
    public String getNeighborhood() { return neighborhood; }
    public String getCity() { return city; }
    public String getState() { return state; }
    public String getZipCode() { return zipCode; }
    public Boolean getIsDefault() { return isDefault; }
}

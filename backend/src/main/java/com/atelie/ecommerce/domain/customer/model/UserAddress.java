package com.atelie.ecommerce.domain.customer.model;

import java.util.UUID;
import java.util.regex.Pattern;

public class UserAddress {
    private static final Pattern ZIP_CODE_PATTERN = Pattern.compile("^\\d{5}-\\d{3}$");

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

    public UserAddress() {}

    public UserAddress(UUID id, UUID userId, String label, String street, String number,
            String complement, String neighborhood, String city, String state,
            String zipCode, Boolean isDefault) {
        this.id = id; this.userId = userId; this.label = label;
        this.street = street; this.number = number; this.complement = complement;
        this.neighborhood = neighborhood; this.city = city; this.state = state;
        this.zipCode = zipCode; this.isDefault = isDefault != null ? isDefault : false;
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }
    public String getStreet() { return street; }
    public void setStreet(String street) { this.street = street; }
    public String getNumber() { return number; }
    public void setNumber(String number) { this.number = number; }
    public String getComplement() { return complement; }
    public void setComplement(String complement) { this.complement = complement; }
    public String getNeighborhood() { return neighborhood; }
    public void setNeighborhood(String neighborhood) { this.neighborhood = neighborhood; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public String getState() { return state; }
    public void setState(String state) { this.state = state; }
    public String getZipCode() { return zipCode; }
    public Boolean getIsDefault() { return isDefault; }
    public void setIsDefault(Boolean isDefault) { this.isDefault = isDefault; }

    public static UserAddressBuilder builder() { return new UserAddressBuilder(); }

    public static class UserAddressBuilder {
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

        public UserAddressBuilder id(UUID id) { this.id = id; return this; }
        public UserAddressBuilder userId(UUID userId) { this.userId = userId; return this; }
        public UserAddressBuilder label(String label) { this.label = label; return this; }
        public UserAddressBuilder street(String street) { this.street = street; return this; }
        public UserAddressBuilder number(String number) { this.number = number; return this; }
        public UserAddressBuilder complement(String complement) { this.complement = complement; return this; }
        public UserAddressBuilder neighborhood(String neighborhood) { this.neighborhood = neighborhood; return this; }
        public UserAddressBuilder city(String city) { this.city = city; return this; }
        public UserAddressBuilder state(String state) { this.state = state; return this; }
        public UserAddressBuilder zipCode(String zipCode) { this.zipCode = zipCode; return this; }
        public UserAddressBuilder isDefault(Boolean isDefault) { this.isDefault = isDefault; return this; }

        public UserAddress build() {
            if (isDefault == null) isDefault = false;
            return new UserAddress(id, userId, label, street, number, complement, neighborhood, city, state, zipCode, isDefault);
        }
    }

    public static UserAddress create(UUID addressId, UUID userId, String label, String street, String number,
            String complement, String neighborhood, String city, String state, String zipCode, Boolean isDefault) {
        if (zipCode == null || !ZIP_CODE_PATTERN.matcher(zipCode).matches()) {
            throw new IllegalArgumentException("Invalid ZIP code format. Expected format: XXXXX-XXX");
        }
        return new UserAddress(addressId, userId, label, street, number, complement, neighborhood, city, state, zipCode, isDefault);
    }

    public void setZipCode(String zipCode) {
        if (zipCode == null || !ZIP_CODE_PATTERN.matcher(zipCode).matches()) {
            throw new IllegalArgumentException("Invalid ZIP code format. Expected format: XXXXX-XXX");
        }
        this.zipCode = zipCode;
    }
	@Override
	public boolean equals(Object other) {
		if (this == other) return true;
		if (other == null || getClass() != other.getClass()) return false;
		UserAddress that = (UserAddress) other;
		return java.util.Objects.equals(id, that.id) &&
				java.util.Objects.equals(userId, that.userId) &&
				java.util.Objects.equals(label, that.label) &&
				java.util.Objects.equals(street, that.street) &&
				java.util.Objects.equals(number, that.number) &&
				java.util.Objects.equals(complement, that.complement) &&
				java.util.Objects.equals(neighborhood, that.neighborhood) &&
				java.util.Objects.equals(city, that.city) &&
				java.util.Objects.equals(state, that.state) &&
				java.util.Objects.equals(zipCode, that.zipCode) &&
				java.util.Objects.equals(isDefault, that.isDefault);
	}

	@Override
	public int hashCode() {
		return java.util.Objects.hash(id, userId, label, street, number, complement, neighborhood, city, state, zipCode, isDefault);
	}

	@Override
	public String toString() {
		return "UserAddress{" +
				"id=" + id +
				", userId=" + userId +
				", label='" + label + '\'' +
				", street='" + street + '\'' +
				", number='" + number + '\'' +
				", complement='" + complement + '\'' +
				", neighborhood='" + neighborhood + '\'' +
				", city='" + city + '\'' +
				", state='" + state + '\'' +
				", zipCode='" + zipCode + '\'' +
				", isDefault=" + isDefault +
				'}';
	}
}

package com.atelie.ecommerce.application.dto.customer;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record UserAddressRequest(String label, @NotBlank(message = "A rua é obrigatória") String street,
		@NotBlank(message = "O número é obrigatório") String number, String complement,
		@NotBlank(message = "O bairro é obrigatório") String neighborhood,
		@NotBlank(message = "A cidade é obrigatória") String city,
		@NotBlank(message = "O estado é obrigatório") @Pattern(regexp = "^[A-Z]{2}$", message = "O estado deve conter 2 letras maiúsculas") String state,
		@NotBlank(message = "O CEP é obrigatório") @Pattern(regexp = "^\\d{5}-?\\d{3}$", message = "O CEP deve estar no formato 00000-000") String zipCode,
		Boolean isDefault) {

    public String getLabel() { return label; }
    public String getStreet() { return street; }
    public String getNumber() { return number; }
    public String getComplement() { return complement; }
    public String getNeighborhood() { return neighborhood; }
    public String getCity() { return city; }
    public String getState() { return state; }
    public String getZipCode() { return zipCode; }
    public Boolean getIsDefault() { return isDefault; }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private String label;
        private String street;
        private String number;
        private String complement;
        private String neighborhood;
        private String city;
        private String state;
        private String zipCode;
        private Boolean isDefault;

        public Builder label(String label) { this.label = label; return this; }
        public Builder street(String street) { this.street = street; return this; }
        public Builder number(String number) { this.number = number; return this; }
        public Builder complement(String complement) { this.complement = complement; return this; }
        public Builder neighborhood(String neighborhood) { this.neighborhood = neighborhood; return this; }
        public Builder city(String city) { this.city = city; return this; }
        public Builder state(String state) { this.state = state; return this; }
        public Builder zipCode(String zipCode) { this.zipCode = zipCode; return this; }
        public Builder isDefault(Boolean isDefault) { this.isDefault = isDefault; return this; }

        public UserAddressRequest build() {
            return new UserAddressRequest(label, street, number, complement, neighborhood, city, state, zipCode, isDefault);
        }
    }
}

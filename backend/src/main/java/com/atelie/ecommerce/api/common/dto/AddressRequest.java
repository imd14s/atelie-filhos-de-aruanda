package com.atelie.ecommerce.api.common.dto;

import com.atelie.ecommerce.api.common.validator.ValidCEP;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AddressRequest {

    @NotBlank(message = "{address.street.required}")
    private String street;

    @NotBlank(message = "{address.number.required}")
    private String number;

    private String complement;

    @NotBlank(message = "{address.neighborhood.required}")
    private String neighborhood;

    @NotBlank(message = "{address.city.required}")
    private String city;

    @NotBlank(message = "{address.state.required}")
    @Size(min = 2, max = 2, message = "{address.state.size}")
    private String state;

    @NotBlank(message = "{address.zipCode.required}")
    @ValidCEP
    private String zipCode;

    private String label;

    private Boolean isDefault;
}
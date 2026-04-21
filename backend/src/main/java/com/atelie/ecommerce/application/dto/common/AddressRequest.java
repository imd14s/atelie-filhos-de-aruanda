package com.atelie.ecommerce.application.dto.common;

import com.atelie.ecommerce.application.validator.ValidCEP;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Builder;



/**
 * DTO para requisições de endereço, agora como Record para garantir imutabilidade e 
 * conformidade com a arquitetura moderna do projeto.
 */
@Builder
public record AddressRequest(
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

    @NotBlank(message = "{address.zipCode.required}")
    @ValidCEP
    String zipCode,

    String label,

    Boolean isDefault
) {
}
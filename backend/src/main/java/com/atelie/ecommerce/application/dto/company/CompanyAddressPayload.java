package com.atelie.ecommerce.application.dto.company;

import jakarta.validation.constraints.Size;

/**
 * Endereço da empresa.
 *
 * @param street       logradouro
 * @param streetNumber número
 * @param complement   complemento
 * @param district     bairro
 * @param cityName     município
 * @param cityIbgeCode código IBGE do município
 * @param stateCode    UF
 * @param zipCode      CEP
 */
public record CompanyAddressPayload(@Size(max = 60, message = "Rua com no máximo 60 caracteres") String street,
		@Size(max = 60, message = "Número com no máximo 60 caracteres") String streetNumber,
		@Size(max = 60, message = "Complemento com no máximo 60 caracteres") String complement,
		@Size(max = 60, message = "Bairro com no máximo 60 caracteres") String district,
		@Size(max = 60, message = "Cidade com no máximo 60 caracteres") String cityName,
		@Size(max = 10, message = "Código IBGE inválido") String cityIbgeCode,
		@Size(max = 2, message = "UF inválida") String stateCode,
		@Size(max = 10, message = "CEP inválido") String zipCode) {
}

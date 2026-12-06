package com.atelie.ecommerce.application.dto.fiscal;

import jakarta.validation.constraints.Size;

/**
 * Endereço usado na nota fiscal (emitente ou destinatário).
 *
 * @param street       logradouro
 * @param streetNumber número
 * @param complement   complemento
 * @param district     bairro
 * @param cityName     município
 * @param cityIbgeCode código IBGE do município (7 dígitos)
 * @param stateCode    UF
 * @param zipCode      CEP
 */
public record FiscalAddressPayload(@Size(max = 60, message = "Logradouro com no máximo 60 caracteres") String street,
		@Size(max = 60, message = "Número com no máximo 60 caracteres") String streetNumber,
		@Size(max = 60, message = "Complemento com no máximo 60 caracteres") String complement,
		@Size(max = 60, message = "Bairro com no máximo 60 caracteres") String district,
		@Size(max = 60, message = "Município com no máximo 60 caracteres") String cityName,
		@Size(max = 10, message = "Código IBGE inválido") String cityIbgeCode,
		@Size(max = 2, message = "UF inválida") String stateCode,
		@Size(max = 10, message = "CEP inválido") String zipCode) {
}

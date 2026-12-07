package com.atelie.ecommerce.domain.fiscal.model;

/**
 * Endereço usado no emitente ou no destinatário da NF-e.
 *
 * @param street       logradouro
 * @param streetNumber número
 * @param complement   complemento (opcional)
 * @param district     bairro
 * @param cityName     nome do município
 * @param cityIbgeCode código IBGE do município (7 dígitos)
 * @param stateCode    sigla da UF
 * @param zipCode      CEP somente com dígitos
 */
public record InvoiceAddress(String street, String streetNumber, String complement, String district,
		String cityName, String cityIbgeCode, String stateCode, String zipCode) {

	/**
	 * Cria uma cópia do endereço com outro código IBGE.
	 *
	 * @param newCityIbgeCode código IBGE a aplicar
	 * @return novo endereço com o código informado
	 */
	public InvoiceAddress withCityIbgeCode(String newCityIbgeCode) {
		return new InvoiceAddress(street, streetNumber, complement, district, cityName, newCityIbgeCode, stateCode,
				zipCode);
	}
}

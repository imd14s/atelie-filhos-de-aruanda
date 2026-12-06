package com.atelie.ecommerce.domain.company.model;

/**
 * Endereço da empresa.
 *
 * @param street       logradouro
 * @param streetNumber número
 * @param complement   complemento
 * @param district     bairro
 * @param cityName     município
 * @param cityIbgeCode código IBGE do município (7 dígitos)
 * @param stateCode    UF
 * @param zipCode      CEP (8 dígitos)
 */
public record CompanyAddress(String street, String streetNumber, String complement, String district, String cityName,
		String cityIbgeCode, String stateCode, String zipCode) {

	/**
	 * Endereço vazio.
	 *
	 * @return endereço sem dados
	 */
	public static CompanyAddress empty() {
		return new CompanyAddress(null, null, null, null, null, null, null, null);
	}
}

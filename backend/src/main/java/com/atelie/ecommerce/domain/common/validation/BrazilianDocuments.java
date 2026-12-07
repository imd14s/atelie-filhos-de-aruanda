package com.atelie.ecommerce.domain.common.validation;

import java.util.Set;

/**
 * Regras de documentos e códigos brasileiros usadas por mais de um módulo
 * (cadastro da empresa, nota fiscal, frete).
 */
public final class BrazilianDocuments {

	/** Siglas das unidades federativas. */
	public static final Set<String> STATE_CODES = Set.of("AC", "AL", "AM", "AP", "BA", "CE", "DF", "ES", "GO",
			"MA", "MG", "MS", "MT", "PA", "PB", "PE", "PI", "PR", "RJ", "RN", "RO", "RR", "RS", "SC", "SE", "SP",
			"TO");

	private BrazilianDocuments() {
	}

	/**
	 * Remove tudo que não for dígito.
	 *
	 * @param value texto de entrada (pode ser nulo)
	 * @return somente os dígitos, ou texto vazio
	 */
	public static String digitsOnly(String value) {
		return value == null ? "" : value.replaceAll("\\D", "");
	}

	/**
	 * Valida um CPF pelos dígitos verificadores (módulo 11).
	 *
	 * @param document CPF com ou sem máscara
	 * @return {@code true} quando válido
	 */
	public static boolean isValidCpf(String document) {
		String digits = digitsOnly(document);
		if (digits.length() != 11 || digits.chars().distinct().count() == 1) {
			return false;
		}
		return cpfDigit(digits, 9, 10) == digits.charAt(9) - '0' && cpfDigit(digits, 10, 11) == digits.charAt(10) - '0';
	}

	/**
	 * Valida um CNPJ numérico pelos dígitos verificadores (módulo 11).
	 *
	 * @param document CNPJ com ou sem máscara
	 * @return {@code true} quando válido
	 */
	public static boolean isValidCnpj(String document) {
		String digits = digitsOnly(document);
		if (digits.length() != 14 || digits.chars().distinct().count() == 1) {
			return false;
		}
		int[] firstWeights = {5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};
		int[] secondWeights = {6, 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};
		return cnpjDigit(digits, firstWeights) == digits.charAt(12) - '0'
				&& cnpjDigit(digits, secondWeights) == digits.charAt(13) - '0';
	}

	/**
	 * Indica se a sigla é de uma UF existente.
	 *
	 * @param stateCode sigla (qualquer caixa)
	 * @return {@code true} quando válida
	 */
	public static boolean isValidStateCode(String stateCode) {
		return stateCode != null && STATE_CODES.contains(stateCode.trim().toUpperCase(java.util.Locale.ROOT));
	}

	/**
	 * Calcula um dígito verificador de CPF.
	 *
	 * @param digits      CPF somente com dígitos
	 * @param length      quantidade de dígitos usados no cálculo
	 * @param firstWeight peso do primeiro dígito
	 * @return dígito verificador calculado
	 */
	private static int cpfDigit(String digits, int length, int firstWeight) {
		int total = 0;
		for (int index = 0; index < length; index++) {
			total += (digits.charAt(index) - '0') * (firstWeight - index);
		}
		int remainder = total % 11;
		return remainder < 2 ? 0 : 11 - remainder;
	}

	/**
	 * Calcula um dígito verificador de CNPJ.
	 *
	 * @param digits  CNPJ somente com dígitos
	 * @param weights pesos do cálculo
	 * @return dígito verificador calculado
	 */
	private static int cnpjDigit(String digits, int[] weights) {
		int total = 0;
		for (int index = 0; index < weights.length; index++) {
			total += (digits.charAt(index) - '0') * weights[index];
		}
		int remainder = total % 11;
		return remainder < 2 ? 0 : 11 - remainder;
	}
}

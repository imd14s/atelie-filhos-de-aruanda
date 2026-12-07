package com.atelie.ecommerce.domain.company.model;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import com.atelie.ecommerce.domain.common.validation.BrazilianDocuments;

/**
 * Confere o formato dos dados informados no cadastro da empresa. Campos vazios
 * são aceitos: cada módulo (nota fiscal, frete) aponta o que lhe falta.
 */
public final class CompanyProfileValidator {

	private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
	private static final Pattern WEB_ADDRESS = Pattern.compile("^https?://[^\\s]+$", Pattern.CASE_INSENSITIVE);

	private CompanyProfileValidator() {
	}

	/**
	 * Lista os problemas de formato do cadastro.
	 *
	 * @param profile cadastro já normalizado
	 * @return mensagens para o admin (vazia quando válido)
	 */
	public static List<String> validate(CompanyProfile profile) {
		List<String> problems = new ArrayList<>();
		if (filled(profile.companyDocument()) && !BrazilianDocuments.isValidCnpj(profile.companyDocument())) {
			problems.add("CNPJ inválido.");
		}
		if (filled(profile.ownerDocument()) && !BrazilianDocuments.isValidCpf(profile.ownerDocument())) {
			problems.add("CPF do responsável inválido.");
		}
		if (filled(profile.stateRegistration()) && profile.stateRegistration().length() < 2) {
			problems.add("Inscrição estadual inválida.");
		}
		CompanyAddress address = profile.safeAddress();
		if (filled(address.zipCode()) && address.zipCode().length() != 8) {
			problems.add("CEP deve ter 8 dígitos.");
		}
		if (filled(address.stateCode()) && !BrazilianDocuments.isValidStateCode(address.stateCode())) {
			problems.add("UF inválida.");
		}
		if (filled(address.cityIbgeCode()) && address.cityIbgeCode().length() != 7) {
			problems.add("Código do município (IBGE) deve ter 7 dígitos.");
		}
		if (filled(profile.contactEmail()) && !EMAIL.matcher(profile.contactEmail()).matches()) {
			problems.add("E-mail de contato inválido.");
		}
		checkPhone(problems, profile.phone(), "Telefone");
		checkPhone(problems, profile.whatsapp(), "WhatsApp");
		checkWebAddress(problems, profile.siteUrl(), "Site");
		checkWebAddress(problems, profile.logoUrl(), "Logo");
		checkWebAddress(problems, profile.instagramUrl(), "Instagram");
		checkWebAddress(problems, profile.tiktokUrl(), "TikTok");
		checkWebAddress(problems, profile.youtubeUrl(), "YouTube");
		checkWebAddress(problems, profile.marketplaceUrl(), "Marketplace");
		return problems;
	}

	/**
	 * Confere telefone com DDD (10 a 13 dígitos, aceitando o 55 do país).
	 *
	 * @param problems lista de problemas
	 * @param value    telefone (somente dígitos)
	 * @param label    nome do campo
	 */
	private static void checkPhone(List<String> problems, String value, String label) {
		if (filled(value) && (value.length() < 10 || value.length() > 13)) {
			problems.add(label + " deve ter DDD e número.");
		}
	}

	/**
	 * Confere endereço web iniciado por http(s).
	 *
	 * @param problems lista de problemas
	 * @param value    endereço
	 * @param label    nome do campo
	 */
	private static void checkWebAddress(List<String> problems, String value, String label) {
		if (filled(value) && !WEB_ADDRESS.matcher(value).matches()) {
			problems.add(label + ": informe o endereço completo começando com https://");
		}
	}

	/**
	 * Indica texto preenchido.
	 *
	 * @param value texto
	 * @return {@code true} quando não vazio
	 */
	private static boolean filled(String value) {
		return value != null && !value.isBlank();
	}
}

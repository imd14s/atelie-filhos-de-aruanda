package com.atelie.ecommerce.core.util;

/**
 * Utilitário de mascaramento de dados pessoais (PII) para uso em logs (LGPD Art. 46).
 *
 * Todos os métodos são null-safe e nunca lançam exceção: diante de qualquer entrada
 * inválida retornam um valor genérico mascarado. Assim, mascarar um dado JAMAIS
 * interrompe o fluxo que estava registrando o log.
 */
public final class PiiMaskingUtil {

	/** Valor retornado quando não há nada seguro a exibir. */
	private static final String FULLY_MASKED = "***";

	/** Quantidade de dígitos finais visíveis em documentos (CPF/CNPJ). */
	private static final int DOCUMENT_VISIBLE_DIGITS = 2;

	/** Quantidade de dígitos finais visíveis em telefones. */
	private static final int PHONE_VISIBLE_DIGITS = 4;

	/** Número de dígitos de um CPF. */
	private static final int CPF_LENGTH = 11;

	/** Número de dígitos de um CNPJ. */
	private static final int CNPJ_LENGTH = 14;

	private PiiMaskingUtil() {
	}

	/**
	 * Mascara um e-mail preservando apenas a primeira letra e o domínio.
	 *
	 * @param email
	 *            e-mail a mascarar (pode ser nulo/vazio).
	 * @return e-mail mascarado no formato {@code j***@dominio.com}, ou {@code ***}
	 *         quando o valor for inválido.
	 */
	public static String maskEmail(String email) {
		if (email == null || email.isBlank()) {
			return FULLY_MASKED;
		}
		int atIndex = email.indexOf('@');
		if (atIndex <= 0 || atIndex == email.length() - 1) {
			return FULLY_MASKED;
		}
		String firstChar = email.substring(0, 1);
		String domain = email.substring(atIndex);
		return firstChar + "***" + domain;
	}

	/**
	 * Mascara um documento (CPF/CNPJ) preservando apenas os dois últimos dígitos.
	 *
	 * @param document
	 *            documento a mascarar (com ou sem pontuação; pode ser nulo).
	 * @return documento mascarado revelando apenas os dois últimos dígitos (formato
	 *         de CPF para 11 dígitos, formato de CNPJ para 14 dígitos), ou um valor
	 *         totalmente mascarado quando inválido.
	 */
	public static String maskDocument(String document) {
		if (document == null) {
			return FULLY_MASKED;
		}
		String digits = document.replaceAll("\\D", "");
		if (digits.length() < DOCUMENT_VISIBLE_DIGITS) {
			return FULLY_MASKED;
		}
		String lastDigits = digits.substring(digits.length() - DOCUMENT_VISIBLE_DIGITS);
		if (digits.length() == CPF_LENGTH) {
			return "***.***.***-" + lastDigits;
		}
		if (digits.length() == CNPJ_LENGTH) {
			return "**.***.***/****-" + lastDigits;
		}
		return FULLY_MASKED + lastDigits;
	}

	/**
	 * Mascara um telefone/celular preservando apenas os quatro últimos dígitos.
	 *
	 * @param phone
	 *            telefone a mascarar (com ou sem pontuação; pode ser nulo).
	 * @return telefone mascarado no formato {@code ****1234}, ou {@code ***} quando
	 *         inválido.
	 */
	public static String maskPhone(String phone) {
		if (phone == null) {
			return FULLY_MASKED;
		}
		String digits = phone.replaceAll("\\D", "");
		if (digits.length() < PHONE_VISIBLE_DIGITS) {
			return FULLY_MASKED;
		}
		String lastDigits = digits.substring(digits.length() - PHONE_VISIBLE_DIGITS);
		return "****" + lastDigits;
	}
}

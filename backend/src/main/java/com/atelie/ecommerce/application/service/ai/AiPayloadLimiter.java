package com.atelie.ecommerce.application.service.ai;

/**
 * Limita o tamanho do conteúdo textual enviado à IA para evitar requests grandes
 * que estouram o limite do modelo e degradam/erram a resposta. Funções puras.
 */
public final class AiPayloadLimiter {

	/** Teto de caracteres da descrição enviada (texto puro, sem HTML/imagens). */
	public static final int MAX_DESCRIPTION_CHARS = 6000;
	/** Teto de caracteres do título enviado. */
	public static final int MAX_TITLE_CHARS = 200;
	/** Teto de caracteres da instrução extra opcional. */
	public static final int MAX_EXTRA_CHARS = 500;

	private AiPayloadLimiter() {
	}

	/**
	 * Trunca um texto a um limite de caracteres preservando o início.
	 *
	 * @param text     texto de entrada (pode ser nulo).
	 * @param maxChars limite máximo de caracteres.
	 * @return texto aparado (nunca nulo).
	 */
	public static String limit(String text, int maxChars) {
		if (text == null) {
			return "";
		}
		String trimmed = text.strip();
		return trimmed.length() <= maxChars ? trimmed : trimmed.substring(0, maxChars).strip();
	}

	/** Limita o título ao teto padrão. */
	public static String limitTitle(String title) {
		return limit(title, MAX_TITLE_CHARS);
	}

	/** Limita a descrição (texto puro) ao teto padrão. */
	public static String limitDescription(String description) {
		return limit(description, MAX_DESCRIPTION_CHARS);
	}

	/** Limita a instrução extra ao teto padrão. */
	public static String limitExtra(String extra) {
		return limit(extra, MAX_EXTRA_CHARS);
	}
}

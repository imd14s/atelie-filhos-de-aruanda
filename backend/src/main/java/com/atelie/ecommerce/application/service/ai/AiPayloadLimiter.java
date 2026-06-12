package com.atelie.ecommerce.application.service.ai;

import java.util.regex.Pattern;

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
	/**
	 * Orçamento de caracteres do prompt da CAPA (Imagen). Conservador: o prompt do
	 * Imagen aceita ~480 tokens; a ~4 chars/token isso dá ~1900 chars, então usamos
	 * 1800 para o prompt inteiro (pré-prompt + título + conteúdo + extra).
	 */
	public static final int MAX_COVER_PROMPT_CHARS = 1800;

	/** Tags de bloco cujo fechamento/quebra vira nova linha ao converter HTML→texto. */
	private static final Pattern BLOCK_BREAK = Pattern
			.compile("(?i)<\\s*(br|/p|/div|/li|/h[1-6]|/tr|/blockquote)\\s*/?\\s*>");
	private static final Pattern ANY_TAG = Pattern.compile("<[^>]+>");
	private static final Pattern BLANK_LINES = Pattern.compile("\\n{3,}");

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

	/**
	 * Converte HTML rico (do editor) em texto puro PRESERVANDO as quebras de linha:
	 * fechamentos de bloco e {@code <br>} viram {@code \n}, as demais tags são
	 * removidas, entidades básicas são decodificadas e sequências de linhas em
	 * branco são colapsadas. Necessário para conseguir "cortar as últimas linhas".
	 *
	 * @param html conteúdo em HTML (pode ser nulo/vazio ou já texto puro).
	 * @return texto em linhas, sem tags (nunca nulo).
	 */
	public static String htmlToText(String html) {
		if (html == null || html.isBlank()) {
			return "";
		}
		String withBreaks = BLOCK_BREAK.matcher(html).replaceAll("\n");
		String noTags = ANY_TAG.matcher(withBreaks).replaceAll("");
		String decoded = noTags.replace("&nbsp;", " ").replace("&amp;", "&").replace("&lt;", "<")
				.replace("&gt;", ">").replace("&quot;", "\"").replace("&#39;", "'");
		// Normaliza cada linha (tira espaços nas bordas) e colapsa blocos em branco.
		String[] rawLines = decoded.split("\n");
		StringBuilder builder = new StringBuilder();
		for (String rawLine : rawLines) {
			builder.append(rawLine.strip()).append('\n');
		}
		return BLANK_LINES.matcher(builder.toString()).replaceAll("\n\n").strip();
	}

	/**
	 * Mantém o texto dentro de {@code maxChars} removendo as ÚLTIMAS linhas até caber.
	 * Se a primeira linha sozinha já estourar, corta o excedente dela. Preserva
	 * sempre o início (o trecho mais relevante para a capa).
	 *
	 * @param text     texto em linhas (use {@link #htmlToText} antes, se for HTML).
	 * @param maxChars orçamento máximo de caracteres (≤ 0 devolve vazio).
	 * @return texto cabendo em {@code maxChars} (nunca nulo).
	 */
	public static String trimTrailingLinesToBudget(String text, int maxChars) {
		if (text == null || maxChars <= 0) {
			return "";
		}
		String trimmed = text.strip();
		if (trimmed.length() <= maxChars) {
			return trimmed;
		}
		String[] lines = trimmed.split("\n");
		StringBuilder builder = new StringBuilder();
		for (String line : lines) {
			int separator = builder.length() == 0 ? 0 : 1; // o "\n" que entraria antes desta linha
			if (builder.length() + separator + line.length() > maxChars) {
				break;
			}
			if (builder.length() > 0) {
				builder.append('\n');
			}
			builder.append(line);
		}
		// Nenhuma linha inteira coube: corta a primeira no limite.
		if (builder.length() == 0) {
			return trimmed.substring(0, maxChars).strip();
		}
		return builder.toString().strip();
	}
}

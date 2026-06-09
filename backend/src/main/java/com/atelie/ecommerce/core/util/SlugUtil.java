package com.atelie.ecommerce.core.util;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Gera slugs amigaveis a URL para variantes de produto.
 *
 * O slug e a chave publica usada nas URLs da loja (ex.:
 * {@code /produto/saia-em-cetim-roxa}), no lugar do UUID. A geracao remove
 * acentos, normaliza para minusculas e troca tudo que nao for alfanumerico
 * por hifen.
 */
public final class SlugUtil {

	private static final Pattern NON_ALNUM = Pattern.compile("[^a-z0-9]+");
	private static final Pattern EDGE_HYPHENS = Pattern.compile("(^-+)|(-+$)");
	private static final Pattern DIACRITICS = Pattern.compile("\\p{InCombiningDiacriticalMarks}+");

	private SlugUtil() {}

	/**
	 * Converte um texto livre em um slug. Retorna string vazia para entrada
	 * nula/em branco.
	 */
	public static String slugify(String text) {
		if (text == null || text.isBlank()) {
			return "";
		}
		String normalized = Normalizer.normalize(text, Normalizer.Form.NFD);
		normalized = DIACRITICS.matcher(normalized).replaceAll("");
		normalized = normalized.toLowerCase(Locale.ROOT);
		normalized = NON_ALNUM.matcher(normalized).replaceAll("-");
		normalized = EDGE_HYPHENS.matcher(normalized).replaceAll("");
		return normalized;
	}

	/** Tamanho padrao quando a variante nao define um (produto sem variacao de tamanho). */
	public static final String DEFAULT_SIZE = "unico";

	/**
	 * Compoe o slug-base de uma variante: titulo + cor + tamanho.
	 *
	 * Regras (fase 1): a cor e descartada quando ausente (produto sem cor
	 * predominante); o tamanho cai para {@link #DEFAULT_SIZE} quando ausente, de
	 * forma que o slug sempre carrega titulo + tamanho. A combinacao
	 * titulo+cor+tamanho e assumida unica por produto.
	 */
	public static String variantSlugBase(String title, String color, String size) {
		String effectiveSize = (size == null || size.isBlank()) ? DEFAULT_SIZE : size;
		return slugifyParts(title, color, effectiveSize);
	}

	/**
	 * Compoe um slug a partir das partes de uma variante (titulo, cor, tamanho),
	 * ignorando partes nulas/vazias. Ex.: ("Saia em Cetim", "Roxa", null) ->
	 * "saia-em-cetim-roxa".
	 */
	public static String slugifyParts(String... parts) {
		StringBuilder builder = new StringBuilder();
		for (String part : parts) {
			if (part != null && !part.isBlank()) {
				if (builder.length() > 0) {
					builder.append(' ');
				}
				builder.append(part);
			}
		}
		return slugify(builder.toString());
	}
}

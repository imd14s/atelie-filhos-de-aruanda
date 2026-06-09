package com.atelie.ecommerce.infrastructure.persistence.product;

import java.text.Normalizer;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Normalizes search terms by stripping diacritics and tokenizing. Provides
 * helper constants for SQL translate() accent stripping.
 */
public final class SearchNormalizer {

	public static final String ACCENTED_CHARS = "áàãâäéèêëíìîïóòõôöúùûüçñÁÀÃÂÄÉÈÊËÍÌÎÏÓÒÕÔÖÚÙÛÜÇÑ";
	public static final String PLAIN_CHARS = "aaaaaeeeeiiiiooooouuuucnAAAAAEEEEIIIIOOOOOUUUUCN";

	private static final Set<String> STOP_WORDS = Set.of("de", "da", "do", "das", "dos", "e", "a", "o", "as", "os",
			"em", "um", "uma");

	private static final Pattern DIACRITICS_PATTERN = Pattern.compile("\\p{InCombiningDiacriticalMarks}+");

	private SearchNormalizer() {
	}

	/**
	 * Normalizes text by lowering, removing diacritics, and trimming.
	 *
	 * @param input
	 *            text to normalize
	 * @return normalized text or empty string if input is null
	 */
	public static String normalize(String input) {
		if (input == null || input.isBlank()) {
			return "";
		}
		String normalized = Normalizer.normalize(input, Normalizer.Form.NFD);
		return DIACRITICS_PATTERN.matcher(normalized).replaceAll("").toLowerCase().trim();
	}

	/**
	 * Tokenizes and filters out PT-BR stop words.
	 *
	 * @param input
	 *            text to tokenize
	 * @return list of meaningful tokens
	 */
	public static List<String> tokenize(String input) {
		if (input == null || input.isBlank()) {
			return List.of();
		}

		String normalized = normalize(input);
		return Arrays.stream(normalized.split("\\s+")).filter(token -> !token.isBlank())
				.filter(token -> !STOP_WORDS.contains(token)).toList();
	}

	/**
	 * Tokenizes without dropping stop words. Used by the storefront search so a
	 * lone short query that happens to be a stop word (e.g. "a", "o", "de") still
	 * yields a usable token instead of an empty result.
	 *
	 * @param input
	 *            text to tokenize
	 * @return list of normalized tokens, stop words included
	 */
	public static List<String> tokenizeAll(String input) {
		if (input == null || input.isBlank()) {
			return List.of();
		}
		String normalized = normalize(input);
		return Arrays.stream(normalized.split("\\s+")).filter(token -> !token.isBlank()).toList();
	}

	/**
	 * Escapes SQL LIKE wildcards (%, _).
	 *
	 * @param token
	 *            string to escape
	 * @return escaped string
	 */
	public static String escapeLikePattern(String token) {
		if (token == null) {
			return "";
		}
		return token.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
	}
}

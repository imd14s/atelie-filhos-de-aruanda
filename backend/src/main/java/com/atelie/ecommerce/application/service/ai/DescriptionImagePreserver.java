package com.atelie.ecommerce.application.service.ai;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Preserva as imagens (`<img>`) de uma descrição rica durante a geração via IA.
 *
 * <p>Antes de enviar à IA, troca cada `<img …>` por um marcador `[[IMAGEM_n]]` e
 * remove o restante do HTML (envia só texto — reduz muito o tamanho). Depois da
 * geração, reinjeta as tags originais nos marcadores. Se a IA descartar algum
 * marcador, as imagens não reinseridas são anexadas ao fim (nunca se perdem).
 */
public final class DescriptionImagePreserver {

	private static final Pattern IMG_TAG = Pattern.compile("<img\\b[^>]*>", Pattern.CASE_INSENSITIVE);
	private static final Pattern ANY_TAG = Pattern.compile("<[^>]+>");
	private static final Pattern MULTISPACE = Pattern.compile("[ \\t\\x0B\\f\\r]{2,}");

	private DescriptionImagePreserver() {
	}

	/** Resultado da extração: texto com marcadores e as tags `<img>` originais, em ordem. */
	public record Extracted(String text, List<String> imageTags) {
	}

	/**
	 * Converte a descrição HTML em texto puro com marcadores de imagem.
	 *
	 * @param html descrição original (pode ser nula/vazia ou texto puro).
	 * @return texto com `[[IMAGEM_n]]` no lugar das imagens + a lista de tags.
	 */
	public static Extracted toModelInput(String html) {
		if (html == null || html.isBlank()) {
			return new Extracted("", List.of());
		}
		List<String> tags = new ArrayList<>();
		Matcher matcher = IMG_TAG.matcher(html);
		StringBuilder withPlaceholders = new StringBuilder();
		while (matcher.find()) {
			tags.add(matcher.group());
			matcher.appendReplacement(withPlaceholders, Matcher.quoteReplacement(" [[IMAGEM_" + tags.size() + "]] "));
		}
		matcher.appendTail(withPlaceholders);

		String text = ANY_TAG.matcher(withPlaceholders.toString()).replaceAll(" ").replace("&nbsp;", " ");
		text = MULTISPACE.matcher(text).replaceAll(" ").trim();
		return new Extracted(text, tags);
	}

	/**
	 * Reinjeta as imagens originais no texto gerado, substituindo os marcadores.
	 *
	 * @param generated texto gerado pela IA (com os marcadores idealmente preservados).
	 * @param imageTags tags `<img>` originais (na ordem extraída).
	 * @return descrição final com as imagens de volta; as não reinseridas vão ao fim.
	 */
	public static String restore(String generated, List<String> imageTags) {
		String result = generated == null ? "" : generated;
		if (imageTags == null || imageTags.isEmpty()) {
			return result;
		}
		StringBuilder leftover = new StringBuilder();
		for (int index = 0; index < imageTags.size(); index++) {
			String placeholder = "[[IMAGEM_" + (index + 1) + "]]";
			String imageTag = imageTags.get(index);
			if (result.contains(placeholder)) {
				result = result.replace(placeholder, imageTag);
			} else {
				leftover.append("\n").append(imageTag);
			}
		}
		return result + leftover;
	}
}

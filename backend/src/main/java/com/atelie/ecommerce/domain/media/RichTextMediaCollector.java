package com.atelie.ecommerce.domain.media;

import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

/**
 * Extrai URLs de mídia ({@code <img>}, {@code <video>}, {@code <source>}) de
 * trechos de HTML rich-text. Usado pelos serviços de deleção para limpar
 * arquivos físicos e linhas em {@code media_assets} que estão referenciadas
 * apenas dentro do HTML (não em tabelas de mídia tipadas).
 *
 * <p>O filtro de path é proposital: só consideramos URLs que claramente
 * pertencem ao nosso storage. URLs de CDNs externas (Cloudinary público,
 * imgur, etc.) ficam de fora porque não temos posse sobre elas.
 */
public final class RichTextMediaCollector {

	// Só consideramos URLs do nosso storage (s3/MinIO via proxy /api/s3-media).
	// URLs de CDNs externas ficam de fora porque não temos posse sobre elas.
	private static final String STORAGE_MARKER = "/api/s3-media/";

	private RichTextMediaCollector() {
	}

	/**
	 * Coleta URLs de mídia em um único trecho de HTML. Retorna vazio se o html
	 * for nulo/em branco ou não contiver tags de mídia relevantes.
	 */
	public static Set<String> collect(String html) {
		if (html == null || html.isBlank()) {
			return Collections.emptySet();
		}
		Set<String> urls = new HashSet<>();
		Document document = Jsoup.parse(html);
		for (Element element : document.select("img[src], video[src], source[src]")) {
			String mediaSrc = element.attr("src");
			if (mediaSrc != null && mediaSrc.contains(STORAGE_MARKER)) {
				urls.add(mediaSrc);
			}
		}
		return urls;
	}

	/**
	 * Atalho para coletar URLs de vários trechos de HTML, mesclando em um único
	 * set. Útil quando uma entidade tem múltiplos campos rich-text (ex.: blog
	 * comment com {@code content} + {@code reply}).
	 */
	public static Set<String> collectAll(Collection<String> htmlFragments) {
		if (htmlFragments == null || htmlFragments.isEmpty()) {
			return Collections.emptySet();
		}
		Set<String> urls = new HashSet<>();
		for (String fragment : htmlFragments) {
			urls.addAll(collect(fragment));
		}
		return urls;
	}
}

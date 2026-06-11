package com.atelie.ecommerce.core.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SlugUtilTest {

	@Test
	@DisplayName("slugify remove acentos, espaços e símbolos")
	void slugify_normalizes() {
		assertEquals("saia-em-cetim", SlugUtil.slugify("Saia em Cetim"));
		assertEquals("umbanda-candomble", SlugUtil.slugify("Umbanda & Candomblé"));
		assertEquals("guia-de-axe", SlugUtil.slugify("  Guia de Axé!!  "));
		assertEquals("3-m-de-roda", SlugUtil.slugify("3 m de roda"));
	}

	@Test
	@DisplayName("slugify retorna vazio para nulo/branco")
	void slugify_blank() {
		assertEquals("", SlugUtil.slugify(null));
		assertEquals("", SlugUtil.slugify("   "));
		assertEquals("", SlugUtil.slugify("!!!"));
	}

	@Test
	@DisplayName("slugifyParts junta título, cor e tamanho ignorando partes vazias")
	void slugifyParts_composes() {
		assertEquals("saia-em-cetim-roxa", SlugUtil.slugifyParts("Saia em Cetim", "Roxa", null));
		assertEquals("saia-roxa-m", SlugUtil.slugifyParts("Saia", "Roxa", "M"));
		assertEquals("saia", SlugUtil.slugifyParts("Saia", "", "   "));
		assertEquals("", SlugUtil.slugifyParts(null, null, null));
	}

	@Test
	@DisplayName("variantSlugBase: tamanho default 'unico'; cor descartada se ausente")
	void variantSlugBase_appliesRules() {
		// Sem cor e sem tamanho => titulo + unico
		assertEquals("saia-unico", SlugUtil.variantSlugBase("Saia", null, null));
		// Com cor, sem tamanho => titulo + cor + unico
		assertEquals("saia-em-cetim-roxa-unico", SlugUtil.variantSlugBase("Saia em Cetim", "Roxa", null));
		// Com tamanho real => mantém o tamanho
		assertEquals("saia-roxa-m", SlugUtil.variantSlugBase("Saia", "Roxa", "M"));
		// Tamanho em branco também cai para unico
		assertEquals("saia-unico", SlugUtil.variantSlugBase("Saia", "  ", "  "));
	}
}

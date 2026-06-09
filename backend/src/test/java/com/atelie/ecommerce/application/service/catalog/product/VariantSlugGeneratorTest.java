package com.atelie.ecommerce.application.service.catalog.product;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductVariantRepository;

@ExtendWith(MockitoExtension.class)
class VariantSlugGeneratorTest {

	@Mock
	private JpaProductVariantRepository variantRepository;

	@InjectMocks
	private VariantSlugGenerator generator;

	@Test
	void generate_semTamanhoUsaDefaultUnico() {
		// Sem tamanho => default "unico"; slug = titulo + cor + unico.
		when(variantRepository.existsBySlug("saia-em-cetim-roxa-unico")).thenReturn(false);
		String slug = generator.generate("Saia em Cetim", "Roxa", null, null, null);
		assertEquals("saia-em-cetim-roxa-unico", slug);
	}

	@Test
	void generate_comTamanhoReal() {
		when(variantRepository.existsBySlug("saia-roxa-m")).thenReturn(false);
		String slug = generator.generate("Saia", "Roxa", "M", null, null);
		assertEquals("saia-roxa-m", slug);
	}

	@Test
	void generate_semCorDescartaCor() {
		// Sem cor => cor descartada; slug = titulo + unico.
		when(variantRepository.existsBySlug("saia-unico")).thenReturn(false);
		String slug = generator.generate("Saia", null, null, null, null);
		assertEquals("saia-unico", slug);
	}

	@Test
	void generate_appendsSuffixWhenSlugTakenInDatabase() {
		when(variantRepository.existsBySlug("saia-roxa-unico")).thenReturn(true);
		when(variantRepository.existsBySlug("saia-roxa-unico-2")).thenReturn(false);
		String slug = generator.generate("Saia", "Roxa", null, null, null);
		assertEquals("saia-roxa-unico-2", slug);
	}

	@Test
	void generate_appendsSuffixWhenReservedInBatch() {
		Set<String> reserved = new HashSet<>();
		reserved.add("saia-roxa-unico");
		// Não toca o banco para o primeiro candidato (já reservado no lote);
		// checa o banco apenas para o "-2".
		when(variantRepository.existsBySlug("saia-roxa-unico-2")).thenReturn(false);
		String slug = generator.generate("Saia", "Roxa", null, null, reserved);
		assertEquals("saia-roxa-unico-2", slug);
	}
}

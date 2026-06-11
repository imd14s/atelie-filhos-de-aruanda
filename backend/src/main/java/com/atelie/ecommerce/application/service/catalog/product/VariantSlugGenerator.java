package com.atelie.ecommerce.application.service.catalog.product;

import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.atelie.ecommerce.core.util.SlugUtil;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductVariantRepository;

/**
 * Gera slugs unicos para variantes de produto. O slug e a chave publica usada
 * nas URLs da loja (no lugar do UUID), composto por titulo + cor + tamanho.
 *
 * A unicidade e garantida tanto contra o banco (variantes ja persistidas)
 * quanto contra um conjunto reservado no lote atual (variantes que estao sendo
 * salvas juntas e ainda nao existem no banco), desambiguando por sufixo
 * numerico ({@code -2}, {@code -3}, ...).
 */
@Component
public class VariantSlugGenerator {

	private final JpaProductVariantRepository variantRepository;

	public VariantSlugGenerator(JpaProductVariantRepository variantRepository) {
		this.variantRepository = variantRepository;
	}

	/**
	 * @param excludeId      id da propria variante (ignorado na checagem de
	 *                       colisao); {@code null} para variante nova.
	 * @param reservedInBatch slugs ja atribuidos no mesmo lote de gravacao.
	 */
	public String generate(String title, String color, String size, UUID excludeId, Set<String> reservedInBatch) {
		// titulo + [cor, se houver] + tamanho (default "unico"); ver SlugUtil.
		String base = SlugUtil.variantSlugBase(title, color, size);
		if (base.isBlank()) {
			base = "produto";
		}
		String candidate = base;
		int suffix = 1;
		while (isTaken(candidate, excludeId, reservedInBatch)) {
			suffix++;
			candidate = base + "-" + suffix;
		}
		return candidate;
	}

	private boolean isTaken(String slug, UUID excludeId, Set<String> reservedInBatch) {
		if (reservedInBatch != null && reservedInBatch.contains(slug)) {
			return true;
		}
		return excludeId == null
				? variantRepository.existsBySlug(slug)
				: variantRepository.existsBySlugAndIdNot(slug, excludeId);
	}
}

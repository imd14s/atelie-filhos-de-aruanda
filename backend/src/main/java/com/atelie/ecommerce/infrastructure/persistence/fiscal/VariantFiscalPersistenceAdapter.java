package com.atelie.ecommerce.infrastructure.persistence.fiscal;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.domain.fiscal.gateway.VariantFiscalGateway;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductVariantRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;

/**
 * Adaptador JPA dos dados fiscais (NCM e GTIN) das variantes do catálogo.
 */
@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class VariantFiscalPersistenceAdapter implements VariantFiscalGateway {

	private final JpaProductVariantRepository repository;

	/**
	 * Busca NCM e GTIN das variantes.
	 *
	 * @param variantIds variantes
	 * @return dados fiscais por variante
	 */
	@Override
	public Map<UUID, VariantFiscalData> findByVariantIds(Collection<UUID> variantIds) {
		Map<UUID, VariantFiscalData> result = new HashMap<>();
		if (variantIds == null || variantIds.isEmpty()) {
			return result;
		}
		List<ProductVariantEntity> variants = repository.findAllByIdIn(List.copyOf(variantIds));
		for (ProductVariantEntity variant : variants) {
			result.put(variant.getId(), new VariantFiscalData(variant.getNcmCode(), variant.getGtin()));
		}
		return result;
	}

	/**
	 * Grava o NCM na variante (ignora variantes inexistentes).
	 *
	 * @param variantId variante
	 * @param ncmCode   NCM com 8 dígitos
	 */
	@Override
	@Transactional
	public void updateNcm(UUID variantId, String ncmCode) {
		if (variantId == null) {
			return;
		}
		repository.findById(variantId).ifPresent(variant -> {
			if (!ncmCode.equals(variant.getNcmCode())) {
				variant.setNcmCode(ncmCode);
				repository.save(variant);
			}
		});
	}
}

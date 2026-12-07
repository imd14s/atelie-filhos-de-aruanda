package com.atelie.ecommerce.domain.fiscal.gateway;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;

/**
 * Porta de leitura e gravação dos dados fiscais das variantes do catálogo.
 */
public interface VariantFiscalGateway {

	/**
	 * Busca os dados fiscais das variantes informadas.
	 *
	 * @param variantIds variantes
	 * @return dados fiscais por variante (variantes sem dados ficam fora do mapa)
	 */
	Map<UUID, VariantFiscalData> findByVariantIds(Collection<UUID> variantIds);

	/**
	 * Lembra o NCM de uma variante para as próximas emissões.
	 *
	 * @param variantId variante
	 * @param ncmCode   NCM com 8 dígitos
	 */
	void updateNcm(UUID variantId, String ncmCode);

	/**
	 * Dados fiscais de uma variante.
	 *
	 * @param ncmCode NCM lembrado (pode ser nulo)
	 * @param gtin código de barras (pode ser nulo)
	 */
	record VariantFiscalData(String ncmCode, String gtin) {
	}
}

package com.atelie.ecommerce.domain.finance.model;

import java.util.UUID;

/**
 * Canal de venda ou de despesa (feira, Mercado Livre, Instagram, site...).
 *
 * <p>
 * A origem é usada tanto para classificar vendas manuais quanto despesas. O
 * canal {@code SITE} existe no cadastro, mas o VGV do site é calculado a partir
 * dos pedidos pagos, não de vendas manuais.
 * </p>
 *
 * @param id        identificador único
 * @param name      nome exibido no painel
 * @param active    indica se a origem pode ser escolhida em novos lançamentos
 * @param channelId canal de venda com taxas ligado a esta origem (opcional)
 */
public record SalesOrigin(UUID id, String name, boolean active, UUID channelId) {

	/**
	 * Origem sem canal de venda ligado.
	 *
	 * @param id     identificador
	 * @param name   nome
	 * @param active ativa
	 */
	public SalesOrigin(UUID id, String name, boolean active) {
		this(id, name, active, null);
	}
}

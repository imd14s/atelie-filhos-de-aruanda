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
 * @param id     identificador único
 * @param name   nome exibido no painel
 * @param active indica se a origem pode ser escolhida em novos lançamentos
 */
public record SalesOrigin(UUID id, String name, boolean active) {
}

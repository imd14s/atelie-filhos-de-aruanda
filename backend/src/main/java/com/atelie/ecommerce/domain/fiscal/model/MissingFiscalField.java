package com.atelie.ecommerce.domain.fiscal.model;

/**
 * Campo obrigatório ausente ou inválido que impede a emissão da nota.
 *
 * @param field   caminho do campo (ex.: {@code recipient.address.cityIbgeCode})
 * @param message explicação em linguagem de negócio do que precisa ser
 *                preenchido
 */
public record MissingFiscalField(String field, String message) {
}

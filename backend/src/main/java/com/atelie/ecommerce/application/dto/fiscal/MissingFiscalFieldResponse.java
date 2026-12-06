package com.atelie.ecommerce.application.dto.fiscal;

/**
 * Dado obrigatório que ainda falta para emitir a nota.
 *
 * @param field   caminho do campo no formulário (ex.: recipient.document)
 * @param message explicação para o admin
 */
public record MissingFiscalFieldResponse(String field, String message) {
}

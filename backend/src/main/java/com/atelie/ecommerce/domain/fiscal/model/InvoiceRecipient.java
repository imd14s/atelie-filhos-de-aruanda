package com.atelie.ecommerce.domain.fiscal.model;

/**
 * Destinatário (cliente) da NF-e.
 *
 * @param name     nome completo ou razão social
 * @param document CPF (11 dígitos) ou CNPJ (14 dígitos), somente números
 * @param email    e-mail para envio da nota (opcional)
 * @param phone    telefone (opcional)
 * @param address  endereço do destinatário
 */
public record InvoiceRecipient(String name, String document, String email, String phone, InvoiceAddress address) {
}

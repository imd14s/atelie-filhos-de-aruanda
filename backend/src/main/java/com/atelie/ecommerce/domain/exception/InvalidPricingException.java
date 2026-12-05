package com.atelie.ecommerce.domain.exception;

/**
 * Erro de validação dos parâmetros de precificação (custos, margem ou taxas
 * inválidas). É um {@link IllegalArgumentException} para preservar os
 * contratos do domínio, mas recebe tratamento HTTP 400 na borda da API.
 */
public class InvalidPricingException extends IllegalArgumentException {

	private static final long serialVersionUID = 1L;

	/**
	 * Cria a exceção com a mensagem de validação.
	 *
	 * @param message motivo da invalidação
	 */
	public InvalidPricingException(String message) {
		super(message);
	}
}

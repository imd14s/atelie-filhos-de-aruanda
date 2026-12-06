package com.atelie.ecommerce.domain.fiscal.model;

/**
 * Resultado de uma chamada à Sefaz.
 *
 * @param success       {@code true} quando a Sefaz aceitou (autorizou ou
 *                      registrou o evento)
 * @param communication {@code false} quando não houve resposta da Sefaz (falha
 *                      de rede, timeout, certificado)
 * @param statusCode    código de retorno (cStat)
 * @param statusMessage mensagem de retorno (xMotivo) ou descrição do erro
 * @param accessKey     chave de acesso (na autorização)
 * @param protocol      número do protocolo
 * @param xmlContent    XML autorizado (nfeProc), quando autorizado
 */
public record SefazOutcome(boolean success, boolean communication, String statusCode, String statusMessage,
		String accessKey, String protocol, String xmlContent) {

	/**
	 * Cria um resultado de falha de comunicação com a Sefaz.
	 *
	 * @param message descrição do erro
	 * @return resultado sem resposta da Sefaz
	 */
	public static SefazOutcome communicationFailure(String message) {
		return new SefazOutcome(false, false, null, message, null, null, null);
	}
}

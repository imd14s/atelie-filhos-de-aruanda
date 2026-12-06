package com.atelie.ecommerce.domain.fiscal.gateway;

import java.time.OffsetDateTime;

import com.atelie.ecommerce.domain.fiscal.model.FiscalCertificate;
import com.atelie.ecommerce.domain.fiscal.model.FiscalCertificateInfo;
import com.atelie.ecommerce.domain.fiscal.model.FiscalSettings;
import com.atelie.ecommerce.domain.fiscal.model.InvoiceDraft;
import com.atelie.ecommerce.domain.fiscal.model.SefazOutcome;

/**
 * Porta de comunicação com o webservice da Sefaz (NF-e modelo 55, leiaute 4.00).
 */
public interface SefazGateway {

	/**
	 * Monta, assina e transmite a NF-e em modo síncrono.
	 *
	 * @param settings      configuração do emitente
	 * @param certificate   certificado A1 em memória
	 * @param draft         dados da nota
	 * @param invoiceNumber número reservado
	 * @param issuedAt      data/hora de emissão
	 * @return resultado da autorização
	 */
	SefazOutcome authorize(FiscalSettings settings, FiscalCertificate certificate, InvoiceDraft draft,
			long invoiceNumber, OffsetDateTime issuedAt);

	/**
	 * Registra o evento de cancelamento da NF-e.
	 *
	 * @param settings    configuração do emitente
	 * @param certificate certificado A1 em memória
	 * @param accessKey   chave de acesso da nota
	 * @param protocol    protocolo de autorização
	 * @param reason      justificativa (15 a 255 caracteres)
	 * @return resultado do evento
	 */
	SefazOutcome cancel(FiscalSettings settings, FiscalCertificate certificate, String accessKey, String protocol,
			String reason);

	/**
	 * Gera o DANFE em PDF a partir do XML autorizado.
	 *
	 * @param authorizedXml XML nfeProc
	 * @return bytes do PDF
	 */
	byte[] generateDanfe(String authorizedXml);

	/**
	 * Abre o certificado A1 com a senha e extrai titular, CNPJ e validade.
	 *
	 * @param certificate certificado e senha
	 * @return dados do certificado
	 * @throws IllegalArgumentException quando o arquivo ou a senha forem inválidos
	 */
	FiscalCertificateInfo readCertificate(FiscalCertificate certificate);
}

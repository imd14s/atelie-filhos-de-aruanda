package com.atelie.ecommerce.domain.fiscal.gateway;

import java.util.Optional;

import com.atelie.ecommerce.domain.fiscal.model.FiscalCertificate;
import com.atelie.ecommerce.domain.fiscal.model.FiscalCertificateInfo;
import com.atelie.ecommerce.domain.fiscal.model.FiscalSettings;

/**
 * Porta de acesso à configuração única de emissão de NF-e.
 */
public interface FiscalSettingsGateway {

	/**
	 * Busca a configuração vigente.
	 *
	 * @return configuração ou vazio quando ainda não existe
	 */
	Optional<FiscalSettings> findCurrent();

	/**
	 * Grava os dados da configuração (exceto certificado, que tem método próprio).
	 *
	 * @param settings configuração a gravar
	 * @return configuração persistida
	 */
	FiscalSettings save(FiscalSettings settings);

	/**
	 * Grava o certificado A1 de forma protegida (criptografado).
	 *
	 * @param certificate certificado e senha
	 * @param info        titular e validade extraídos do certificado
	 * @return configuração atualizada
	 */
	FiscalSettings saveCertificate(FiscalCertificate certificate, FiscalCertificateInfo info);

	/**
	 * Recupera o certificado A1 descriptografado para uso em memória.
	 *
	 * @return certificado, ou vazio quando não configurado ou ilegível
	 */
	Optional<FiscalCertificate> findCertificate();

	/**
	 * Reserva o próximo número de NF-e de forma atômica (bloqueio da linha) e
	 * avança o contador.
	 *
	 * @return número reservado
	 */
	long reserveNextInvoiceNumber();
}

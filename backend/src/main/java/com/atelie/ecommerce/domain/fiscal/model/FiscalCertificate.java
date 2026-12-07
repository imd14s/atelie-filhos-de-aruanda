package com.atelie.ecommerce.domain.fiscal.model;

import java.util.Arrays;

/**
 * Certificado digital A1 (arquivo PKCS#12) já descriptografado, usado somente em
 * memória para assinar e transmitir a NF-e.
 */
public final class FiscalCertificate {

	private final byte[] pfxContent;
	private final String password;

	/**
	 * Cria o certificado copiando o conteúdo recebido.
	 *
	 * @param pfxContent bytes do arquivo .pfx/.p12
	 * @param password   senha do certificado
	 */
	public FiscalCertificate(byte[] pfxContent, String password) {
		this.pfxContent = pfxContent == null ? new byte[0] : Arrays.copyOf(pfxContent, pfxContent.length);
		this.password = password;
	}

	/**
	 * Devolve uma cópia dos bytes do certificado.
	 *
	 * @return conteúdo do arquivo .pfx
	 */
	public byte[] getPfxContent() {
		return Arrays.copyOf(pfxContent, pfxContent.length);
	}

	/**
	 * Devolve a senha do certificado.
	 *
	 * @return senha
	 */
	public String getPassword() {
		return password;
	}
}

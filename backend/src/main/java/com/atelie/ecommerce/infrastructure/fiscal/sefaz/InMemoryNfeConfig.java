package com.atelie.ecommerce.infrastructure.fiscal.sefaz;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.security.KeyStore;
import java.security.KeyStoreException;
import java.security.NoSuchAlgorithmException;
import java.security.cert.CertificateException;
import java.util.TimeZone;

import com.atelie.ecommerce.domain.fiscal.model.FiscalCertificate;
import com.atelie.ecommerce.domain.fiscal.model.FiscalEnvironment;
import com.fincatto.documentofiscal.DFAmbiente;
import com.fincatto.documentofiscal.DFUnidadeFederativa;
import com.fincatto.documentofiscal.nfe.NFeConfig;

/**
 * Configuração da biblioteca NF-e montada inteiramente em memória: o certificado
 * A1 e a cadeia de certificados da Sefaz nunca são gravados em disco.
 */
public class InMemoryNfeConfig extends NFeConfig {

	private static final int REQUEST_TIMEOUT_MILLIS = 30_000;

	private final DFUnidadeFederativa issuerState;
	private final FiscalEnvironment environment;
	private final FiscalCertificate certificate;
	private final byte[] chainContent;
	private final String chainPassword;
	private KeyStore certificateKeyStore;
	private KeyStore chainKeyStore;

	/**
	 * Cria a configuração.
	 *
	 * @param issuerState   UF do emitente
	 * @param environment   ambiente da Sefaz
	 * @param certificate   certificado A1 em memória
	 * @param chainContent  cadeia de certificados da Sefaz (PKCS12)
	 * @param chainPassword senha da cadeia
	 */
	public InMemoryNfeConfig(DFUnidadeFederativa issuerState, FiscalEnvironment environment,
			FiscalCertificate certificate, byte[] chainContent, String chainPassword) {
		super();
		this.issuerState = issuerState;
		this.environment = environment;
		this.certificate = certificate;
		this.chainContent = chainContent == null ? new byte[0] : chainContent.clone();
		this.chainPassword = chainPassword;
	}

	/**
	 * Devolve a UF autorizadora (UF do emitente).
	 *
	 * @return UF do emitente
	 */
	@Override
	public DFUnidadeFederativa getCUF() {
		return issuerState;
	}

	/**
	 * Devolve o ambiente configurado pelo admin.
	 *
	 * @return homologação ou produção
	 */
	@Override
	public DFAmbiente getAmbiente() {
		return NfeDocumentBuilder.toLibraryEnvironment(environment);
	}

	/**
	 * Devolve o fuso horário oficial usado nas datas da nota.
	 *
	 * @return fuso de São Paulo
	 */
	@Override
	public TimeZone getTimeZone() {
		return TimeZone.getTimeZone("America/Sao_Paulo");
	}

	/**
	 * Carrega (uma única vez) o certificado A1 a partir dos bytes em memória.
	 *
	 * @return keystore PKCS12 do certificado
	 * @throws KeyStoreException quando o arquivo ou a senha forem inválidos
	 */
	@Override
	public KeyStore getCertificadoKeyStore() throws KeyStoreException {
		if (certificateKeyStore == null) {
			certificateKeyStore = loadKeyStore(certificate.getPfxContent(), certificate.getPassword());
		}
		return certificateKeyStore;
	}

	/**
	 * Devolve a senha do certificado A1.
	 *
	 * @return senha
	 */
	@Override
	public String getCertificadoSenha() {
		return certificate.getPassword();
	}

	/**
	 * Carrega (uma única vez) a cadeia de certificados da Sefaz.
	 *
	 * @return keystore da cadeia
	 * @throws KeyStoreException quando a cadeia for inválida
	 */
	@Override
	public KeyStore getCadeiaCertificadosKeyStore() throws KeyStoreException {
		if (chainKeyStore == null) {
			chainKeyStore = loadKeyStore(chainContent, chainPassword);
		}
		return chainKeyStore;
	}

	/**
	 * Devolve a senha da cadeia de certificados.
	 *
	 * @return senha da cadeia
	 */
	@Override
	public String getCadeiaCertificadosSenha() {
		return chainPassword;
	}

	/**
	 * Tempo máximo de conexão com a Sefaz.
	 *
	 * @return tempo em milissegundos
	 */
	@Override
	public int getTimeoutRequisicaoEmMillis() {
		return REQUEST_TIMEOUT_MILLIS;
	}

	/**
	 * Tempo máximo de espera pela resposta da Sefaz.
	 *
	 * @return tempo em milissegundos
	 */
	@Override
	public int getSoTimeoutEmMillis() {
		return REQUEST_TIMEOUT_MILLIS;
	}

	/**
	 * Abre um keystore PKCS12 a partir de bytes.
	 *
	 * @param content  conteúdo do arquivo
	 * @param password senha
	 * @return keystore carregado
	 * @throws KeyStoreException quando não for possível abrir
	 */
	static KeyStore loadKeyStore(byte[] content, String password) throws KeyStoreException {
		KeyStore keyStore = KeyStore.getInstance("PKCS12");
		try (InputStream stream = new ByteArrayInputStream(content)) {
			keyStore.load(stream, password == null ? new char[0] : password.toCharArray());
			return keyStore;
		} catch (IOException | NoSuchAlgorithmException | CertificateException exception) {
			throw new KeyStoreException("Não foi possível abrir o certificado: " + exception.getMessage(), exception);
		}
	}
}

package com.atelie.ecommerce.infrastructure.fiscal.sefaz;

import java.security.KeyStore;
import java.security.KeyStoreException;
import java.security.cert.X509Certificate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.net.ssl.SSLException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.atelie.ecommerce.domain.fiscal.gateway.SefazGateway;
import com.atelie.ecommerce.domain.fiscal.model.FiscalCertificate;
import com.atelie.ecommerce.domain.fiscal.model.FiscalCertificateInfo;
import com.atelie.ecommerce.domain.fiscal.model.FiscalEnvironment;
import com.atelie.ecommerce.domain.fiscal.model.FiscalSettings;
import com.atelie.ecommerce.domain.fiscal.model.InvoiceDraft;
import com.atelie.ecommerce.domain.fiscal.model.SefazOutcome;
import com.fincatto.documentofiscal.DFUnidadeFederativa;
import com.fincatto.documentofiscal.nfe400.classes.NFProtocoloInfo;
import com.fincatto.documentofiscal.nfe400.classes.evento.NFEventoRetorno;
import com.fincatto.documentofiscal.nfe400.classes.evento.NFInfoEventoRetorno;
import com.fincatto.documentofiscal.nfe400.classes.lote.envio.NFCancelamentoRetornoDados;
import com.fincatto.documentofiscal.nfe400.classes.lote.envio.NFLoteEnvio;
import com.fincatto.documentofiscal.nfe400.classes.lote.envio.NFLoteEnvioRetorno;
import com.fincatto.documentofiscal.nfe400.classes.lote.envio.NFLoteEnvioRetornoDados;
import com.fincatto.documentofiscal.nfe400.classes.lote.envio.NFLoteIndicadorProcessamento;
import com.fincatto.documentofiscal.nfe400.classes.nota.NFNota;
import com.fincatto.documentofiscal.nfe400.classes.nota.NFNotaProcessada;
import com.fincatto.documentofiscal.nfe400.danfe.NFGeraDanfe;
import com.fincatto.documentofiscal.nfe400.webservices.WSFacade;
import com.fincatto.documentofiscal.utils.DFCadeiaCertificados;

/**
 * Implementação da comunicação com a Sefaz usando a biblioteca open source
 * {@code com.github.wmixvideo:nfe} (Apache-2.0).
 *
 * <p>
 * Autorização sempre síncrona (NT 2023.002 extingue o modo assíncrono). A
 * cadeia de certificados dos servidores da Sefaz é baixada pela própria
 * biblioteca e mantida apenas em memória, sendo regenerada se houver erro de
 * SSL (a Sefaz troca seus certificados periodicamente).
 * </p>
 */
@Component
public class WmixSefazGateway implements SefazGateway {

	private static final Logger LOGGER = LoggerFactory.getLogger(WmixSefazGateway.class);

	/** cStat de nota autorizada (100) e autorizada fora de prazo (150). */
	private static final Set<String> AUTHORIZED_CODES = Set.of("100", "150");

	/** cStat de evento registrado (135) e cancelamento fora de prazo (155). */
	private static final Set<Integer> EVENT_REGISTERED_CODES = Set.of(135, 155);

	private static final Pattern CNPJ_IN_SUBJECT = Pattern.compile(":(\\d{14})");

	private final Map<FiscalEnvironment, byte[]> chainCache = new ConcurrentHashMap<>();
	private final String chainPassword = UUID.randomUUID().toString();

	/**
	 * Monta, assina e transmite a NF-e em modo síncrono.
	 *
	 * @param settings      configuração do emitente
	 * @param certificate   certificado A1
	 * @param draft         rascunho completo
	 * @param invoiceNumber número reservado
	 * @param issuedAt      data/hora de emissão
	 * @return resultado da autorização
	 */
	@Override
	public SefazOutcome authorize(FiscalSettings settings, FiscalCertificate certificate, InvoiceDraft draft,
			long invoiceNumber, OffsetDateTime issuedAt) {
		NFNota nota;
		try {
			nota = NfeDocumentBuilder.build(settings, draft, invoiceNumber, issuedAt);
		} catch (IllegalArgumentException | IllegalStateException exception) {
			return new SefazOutcome(false, true, "VALIDACAO", "Dados inválidos para a NF-e: " + exception.getMessage(),
					null, null, null);
		}
		NFLoteEnvio batch = new NFLoteEnvio();
		batch.setIdLote(String.valueOf(System.currentTimeMillis() % 1_000_000_000_000_000L));
		batch.setVersao("4.00");
		batch.setIndicadorProcessamento(NFLoteIndicadorProcessamento.PROCESSAMENTO_SINCRONO);
		batch.setNotas(Collections.singletonList(nota));
		try {
			NFLoteEnvioRetornoDados result = withFacade(settings, certificate, facade -> facade.enviaLote(batch));
			return toAuthorizationOutcome(result);
		} catch (IllegalArgumentException | IllegalStateException exception) {
			return new SefazOutcome(false, true, "VALIDACAO", "Dados inválidos para a NF-e: " + exception.getMessage(),
					null, null, null);
		} catch (Exception exception) {
			LOGGER.error("Falha de comunicação ao autorizar NF-e número {}", invoiceNumber, exception);
			return new SefazOutcome(false, false, null, describe(exception), nota.getInfo().getChaveAcesso(), null,
					null);
		}
	}

	/**
	 * Registra o evento de cancelamento da NF-e.
	 *
	 * @param settings    configuração
	 * @param certificate certificado A1
	 * @param accessKey   chave de acesso
	 * @param protocol    protocolo de autorização
	 * @param reason      justificativa
	 * @return resultado do evento
	 */
	@Override
	public SefazOutcome cancel(FiscalSettings settings, FiscalCertificate certificate, String accessKey,
			String protocol, String reason) {
		try {
			NFCancelamentoRetornoDados result = withFacade(settings, certificate,
					facade -> facade.cancelaNota(accessKey, protocol, reason));
			List<NFEventoRetorno> events = result.getRetorno() == null ? null : result.getRetorno().getEventoRetorno();
			if (events == null || events.isEmpty()) {
				return new SefazOutcome(false, true,
						result.getRetorno() == null ? null : String.valueOf(result.getRetorno().getCodigoStatusReposta()),
						result.getRetorno() == null ? "Sem resposta da Sefaz" : result.getRetorno().getMotivo(), accessKey,
						null, null);
			}
			NFInfoEventoRetorno event = events.get(0).getInfoEventoRetorno();
			boolean registered = event.getCodigoStatus() != null
					&& EVENT_REGISTERED_CODES.contains(event.getCodigoStatus());
			return new SefazOutcome(registered, true, String.valueOf(event.getCodigoStatus()), event.getMotivo(),
					accessKey, event.getNumeroProtocolo(), null);
		} catch (IllegalArgumentException | IllegalStateException exception) {
			return new SefazOutcome(false, true, "VALIDACAO", exception.getMessage(), accessKey, null, null);
		} catch (Exception exception) {
			LOGGER.error("Falha de comunicação ao cancelar NF-e {}", accessKey, exception);
			return SefazOutcome.communicationFailure(describe(exception));
		}
	}

	/**
	 * Gera o DANFE (PDF) sem acessar a Sefaz.
	 *
	 * @param authorizedXml XML nfeProc
	 * @return bytes do PDF
	 */
	@Override
	public byte[] generateDanfe(String authorizedXml) {
		return new NFGeraDanfe().gerar(authorizedXml, null);
	}

	/**
	 * Abre o certificado A1 e extrai titular, CNPJ e validade.
	 *
	 * @param certificate certificado e senha
	 * @return dados do certificado
	 */
	@Override
	public FiscalCertificateInfo readCertificate(FiscalCertificate certificate) {
		try {
			KeyStore keyStore = InMemoryNfeConfig.loadKeyStore(certificate.getPfxContent(),
					certificate.getPassword());
			Enumeration<String> aliases = keyStore.aliases();
			while (aliases.hasMoreElements()) {
				String alias = aliases.nextElement();
				if (keyStore.isKeyEntry(alias) && keyStore.getCertificate(alias) instanceof X509Certificate x509) {
					String subject = x509.getSubjectX500Principal().getName();
					String holder = extractCommonName(subject);
					Matcher matcher = CNPJ_IN_SUBJECT.matcher(holder);
					String companyDocument = matcher.find() ? matcher.group(1) : null;
					OffsetDateTime expiresAt = x509.getNotAfter().toInstant().atOffset(ZoneOffset.UTC);
					return new FiscalCertificateInfo(holder, companyDocument, expiresAt);
				}
			}
			throw new IllegalArgumentException("O arquivo não contém um certificado com chave privada.");
		} catch (KeyStoreException exception) {
			throw new IllegalArgumentException("Não foi possível abrir o certificado. Confira o arquivo e a senha.",
					exception);
		}
	}

	/**
	 * Executa uma operação com a fachada da biblioteca, regenerando a cadeia de
	 * certificados da Sefaz uma vez em caso de erro de SSL.
	 *
	 * @param settings    configuração
	 * @param certificate certificado A1
	 * @param operation   operação a executar
	 * @param <T>         tipo do retorno
	 * @return retorno da operação
	 * @throws Exception quando a operação falhar
	 */
	private <T> T withFacade(FiscalSettings settings, FiscalCertificate certificate, FacadeOperation<T> operation)
			throws Exception {
		try {
			return runOnce(settings, certificate, operation);
		} catch (SSLException exception) {
			LOGGER.warn("Erro de SSL com a Sefaz; regenerando a cadeia de certificados e tentando novamente.");
			chainCache.remove(settings.environment());
			return runOnce(settings, certificate, operation);
		}
	}

	/**
	 * Abre a fachada, executa a operação e fecha as conexões.
	 *
	 * @param settings    configuração
	 * @param certificate certificado A1
	 * @param operation   operação
	 * @param <T>         tipo do retorno
	 * @return retorno da operação
	 * @throws Exception quando a operação falhar
	 */
	private <T> T runOnce(FiscalSettings settings, FiscalCertificate certificate, FacadeOperation<T> operation)
			throws Exception {
		DFUnidadeFederativa issuerState = DFUnidadeFederativa
				.valueOfCodigo(settings.address().stateCode().trim().toUpperCase(Locale.ROOT));
		InMemoryNfeConfig config = new InMemoryNfeConfig(issuerState, settings.environment(), certificate,
				chainFor(settings.environment()), chainPassword);
		try (WSFacade facade = new WSFacade(config)) {
			return operation.apply(facade);
		}
	}

	/**
	 * Devolve a cadeia de certificados da Sefaz do ambiente, gerando-a na primeira
	 * vez.
	 *
	 * @param environment ambiente
	 * @return cadeia em formato PKCS12
	 * @throws Exception quando não for possível baixar a cadeia
	 */
	private byte[] chainFor(FiscalEnvironment environment) throws Exception {
		byte[] cached = chainCache.get(environment);
		if (cached != null) {
			return cached;
		}
		byte[] generated = DFCadeiaCertificados
				.geraCadeiaCertificados(NfeDocumentBuilder.toLibraryEnvironment(environment), chainPassword);
		chainCache.put(environment, generated);
		return generated;
	}

	/**
	 * Converte o retorno do lote síncrono em resultado do domínio, já com o XML
	 * autorizado (nfeProc) quando a nota for autorizada.
	 *
	 * @param result retorno da biblioteca
	 * @return resultado da autorização
	 */
	private SefazOutcome toAuthorizationOutcome(NFLoteEnvioRetornoDados result) {
		NFLoteEnvioRetorno batchReturn = result.getRetorno();
		NFProtocoloInfo protocol = batchReturn.getProtocoloInfo();
		if (protocol == null) {
			return new SefazOutcome(false, true, batchReturn.getStatus(), batchReturn.getMotivo(), null, null, null);
		}
		boolean authorized = AUTHORIZED_CODES.contains(protocol.getStatus());
		String authorizedXml = null;
		if (authorized) {
			NFNota signed = result.getLoteAssinado().getNotas().get(0);
			authorizedXml = NFNotaProcessada.gera(signed, protocol).toString();
		}
		return new SefazOutcome(authorized, true, protocol.getStatus(), protocol.getMotivo(), protocol.getChave(),
				protocol.getNumeroProtocolo(), authorizedXml);
	}

	/**
	 * Descreve uma exceção de forma legível para o admin.
	 *
	 * @param exception exceção
	 * @return descrição
	 */
	private String describe(Exception exception) {
		String message = exception.getMessage() == null ? exception.getClass().getSimpleName() : exception.getMessage();
		return "Não foi possível falar com a Sefaz: " + message;
	}

	/**
	 * Extrai o CN do nome do titular do certificado.
	 *
	 * @param subject nome X.500 completo
	 * @return CN, ou o nome completo quando não houver CN
	 */
	private static String extractCommonName(String subject) {
		for (String part : subject.split(",")) {
			String trimmed = part.trim();
			if (trimmed.toUpperCase(Locale.ROOT).startsWith("CN=")) {
				return trimmed.substring(3);
			}
		}
		return subject;
	}

	/**
	 * Operação executada com a fachada da biblioteca.
	 *
	 * @param <T> tipo do retorno
	 */
	@FunctionalInterface
	private interface FacadeOperation<T> {

		/**
		 * Executa a operação.
		 *
		 * @param facade fachada aberta
		 * @return retorno
		 * @throws Exception em caso de falha
		 */
		T apply(WSFacade facade) throws Exception;
	}
}

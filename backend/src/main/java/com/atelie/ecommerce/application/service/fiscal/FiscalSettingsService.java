package com.atelie.ecommerce.application.service.fiscal;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

import org.springframework.stereotype.Service;

import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.audit.AuditService;
import com.atelie.ecommerce.domain.audit.model.AuditAction;
import com.atelie.ecommerce.domain.audit.model.AuditResource;
import com.atelie.ecommerce.domain.exception.BusinessException;
import com.atelie.ecommerce.domain.fiscal.gateway.FiscalSettingsGateway;
import com.atelie.ecommerce.domain.fiscal.gateway.SefazGateway;
import com.atelie.ecommerce.domain.fiscal.model.FiscalCertificate;
import com.atelie.ecommerce.domain.fiscal.model.FiscalCertificateInfo;
import com.atelie.ecommerce.domain.fiscal.model.FiscalDataValidator;
import com.atelie.ecommerce.domain.fiscal.model.FiscalSettings;
import com.atelie.ecommerce.domain.fiscal.model.MissingFiscalField;

/**
 * Casos de uso da configuração de emissão de NF-e: consultar, salvar, enviar o
 * certificado A1 e verificar se a loja está pronta para emitir.
 */
@Service
public class FiscalSettingsService {

	/** Tamanho máximo aceito para o arquivo do certificado A1 (50 KB). */
	public static final int MAX_CERTIFICATE_BYTES = 50 * 1024;

	private final FiscalSettingsGateway settingsGateway;
	private final SefazGateway sefazGateway;
	private final AuditService auditService;

	/**
	 * Cria o serviço.
	 *
	 * @param settingsGateway porta da configuração
	 * @param sefazGateway    porta da Sefaz (leitura do certificado)
	 * @param auditService    registro de auditoria
	 */
	public FiscalSettingsService(FiscalSettingsGateway settingsGateway, SefazGateway sefazGateway,
			AuditService auditService) {
		this.settingsGateway = settingsGateway;
		this.sefazGateway = sefazGateway;
		this.auditService = auditService;
	}

	/**
	 * Devolve a configuração atual. O emitente (razão social, CNPJ, IE, endereço,
	 * telefone) vem do cadastro único da empresa.
	 *
	 * @return configuração atual
	 */
	public FiscalSettings currentSettings() {
		return settingsGateway.findCurrent().orElseGet(FiscalSettings::defaults);
	}

	/**
	 * Lista o que falta para a loja conseguir emitir notas.
	 *
	 * @return pendências (vazia quando pronta)
	 */
	public List<MissingFiscalField> readiness() {
		FiscalSettings settings = settingsGateway.findCurrent().orElseGet(FiscalSettings::defaults);
		return FiscalDataValidator.validateSettings(settings, OffsetDateTime.now(ZoneOffset.UTC));
	}

	/**
	 * Salva a configuração informada pelo admin.
	 *
	 * @param requested configuração desejada (dados do certificado são ignorados)
	 * @param principal admin que alterou
	 * @return configuração salva
	 */
	public FiscalSettings update(FiscalSettings requested, UserPrincipal principal) {
		if (requested.nextInvoiceNumber() < 1 || requested.nextInvoiceNumber() > 999_999_999L) {
			throw new BusinessException("O próximo número da nota deve estar entre 1 e 999.999.999.");
		}
		if (requested.invoiceSeries() < 0 || requested.invoiceSeries() > 999) {
			throw new BusinessException("A série deve estar entre 0 e 999.");
		}
		FiscalSettings previous = settingsGateway.findCurrent().orElseGet(FiscalSettings::defaults);
		// Dados do emitente não são alterados aqui: pertencem ao cadastro da empresa.
		FiscalSettings normalized = new FiscalSettings(previous.id(), requested.automaticEmission(),
				requested.environment(), requested.invoiceSeries(), requested.nextInvoiceNumber(),
				previous.legalName(), previous.tradeName(), previous.companyDocument(), previous.stateRegistration(),
				previous.address(), previous.phone(),
				emptyToNull(FiscalDataValidator.digitsOnly(requested.defaultNcm())),
				requested.operationNature() == null || requested.operationNature().isBlank()
						? FiscalSettings.DEFAULT_OPERATION_NATURE
						: requested.operationNature().trim(),
				trimToNull(requested.additionalInfo()), previous.certificateConfigured(), previous.certificateHolder(),
				previous.certificateExpiresAt(), previous.updatedAt());
		FiscalSettings saved = settingsGateway.save(normalized);
		auditService.log(AuditAction.UPDATE, AuditResource.FISCAL, "fiscal-settings",
				describeChange(previous, saved), principal);
		return saved;
	}

	/**
	 * Valida e grava o certificado digital A1.
	 *
	 * @param content   bytes do arquivo .pfx/.p12
	 * @param password  senha do certificado
	 * @param principal admin que enviou
	 * @return configuração atualizada (com titular e validade)
	 */
	public FiscalSettings uploadCertificate(byte[] content, String password, UserPrincipal principal) {
		if (content == null || content.length == 0) {
			throw new BusinessException("Selecione o arquivo do certificado (.pfx ou .p12).");
		}
		if (content.length > MAX_CERTIFICATE_BYTES) {
			throw new BusinessException("O arquivo é grande demais para um certificado A1.");
		}
		if (password == null || password.isEmpty()) {
			throw new BusinessException("Informe a senha do certificado.");
		}
		FiscalCertificate certificate = new FiscalCertificate(content, password);
		FiscalCertificateInfo info;
		try {
			info = sefazGateway.readCertificate(certificate);
		} catch (IllegalArgumentException exception) {
			throw new BusinessException("Não foi possível abrir o certificado. Confira o arquivo e a senha.");
		}
		if (info.expiresAt() != null && info.expiresAt().isBefore(OffsetDateTime.now(ZoneOffset.UTC))) {
			throw new BusinessException("Este certificado está vencido. Envie um certificado válido.");
		}
		FiscalSettings current = settingsGateway.findCurrent().orElseGet(FiscalSettings::defaults);
		String configuredDocument = FiscalDataValidator.digitsOnly(current.companyDocument());
		if (info.companyDocument() != null && !configuredDocument.isEmpty()
				&& !configuredDocument.equals(info.companyDocument())) {
			throw new BusinessException("O certificado pertence a outro CNPJ (" + info.companyDocument()
					+ "). Confira o CNPJ em Configurações › Empresa.");
		}
		FiscalSettings saved = settingsGateway.saveCertificate(certificate, info);
		auditService.log(AuditAction.UPDATE, AuditResource.FISCAL, "fiscal-certificate",
				"Certificado A1 atualizado. Titular: " + info.holder() + ". Validade: " + info.expiresAt(), principal);
		return saved;
	}

	/**
	 * Descreve as mudanças relevantes para a auditoria.
	 *
	 * @param previous configuração anterior
	 * @param saved    configuração salva
	 * @return texto da auditoria
	 */
	private String describeChange(FiscalSettings previous, FiscalSettings saved) {
		return "Configuração da NF-e atualizada. Emissão automática: "
				+ (saved.automaticEmission() ? "ligada" : "desligada") + " (antes "
				+ (previous.automaticEmission() ? "ligada" : "desligada") + "). Ambiente: " + saved.environment()
				+ " (antes " + previous.environment() + "). Série " + saved.invoiceSeries() + ", próximo número "
				+ saved.nextInvoiceNumber() + ".";
	}

	/**
	 * Remove espaços e converte texto vazio em nulo.
	 *
	 * @param value texto
	 * @return texto ajustado ou nulo
	 */
	private static String trimToNull(String value) {
		return value == null ? null : emptyToNull(value.trim());
	}

	/**
	 * Converte texto vazio em nulo.
	 *
	 * @param value texto
	 * @return texto ou nulo
	 */
	private static String emptyToNull(String value) {
		return value == null || value.isEmpty() ? null : value;
	}
}

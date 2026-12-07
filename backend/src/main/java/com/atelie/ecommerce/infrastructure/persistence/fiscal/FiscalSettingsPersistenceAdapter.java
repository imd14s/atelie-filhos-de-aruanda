package com.atelie.ecommerce.infrastructure.persistence.fiscal;

import java.util.Base64;
import java.util.Optional;

import lombok.RequiredArgsConstructor;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.domain.company.gateway.CompanyProfileGateway;
import com.atelie.ecommerce.domain.company.model.CompanyAddress;
import com.atelie.ecommerce.domain.company.model.CompanyProfile;
import com.atelie.ecommerce.domain.fiscal.gateway.FiscalSettingsGateway;
import com.atelie.ecommerce.domain.fiscal.model.FiscalCertificate;
import com.atelie.ecommerce.domain.fiscal.model.FiscalCertificateInfo;
import com.atelie.ecommerce.domain.fiscal.model.FiscalEnvironment;
import com.atelie.ecommerce.domain.fiscal.model.FiscalSettings;
import com.atelie.ecommerce.domain.fiscal.model.InvoiceAddress;
import com.atelie.ecommerce.infrastructure.persistence.fiscal.entity.FiscalSettingsEntity;
import com.atelie.ecommerce.infrastructure.security.EncryptionUtility;

/**
 * Adaptador JPA da configuração de NF-e. Criptografa o certificado A1 e a senha
 * antes de gravar e só os descriptografa sob demanda, em memória.
 */
@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class FiscalSettingsPersistenceAdapter implements FiscalSettingsGateway {

	private static final Logger LOGGER = LoggerFactory.getLogger(FiscalSettingsPersistenceAdapter.class);

	private final JpaFiscalSettingsRepository repository;
	private final EncryptionUtility encryptionUtility;
	private final CompanyProfileGateway companyProfileGateway;

	/**
	 * Busca a configuração vigente.
	 *
	 * @return configuração ou vazio
	 */
	@Override
	public Optional<FiscalSettings> findCurrent() {
		return repository.findFirstByOrderByUpdatedAtDesc().map(this::toDomain);
	}

	/**
	 * Grava os dados da configuração preservando certificado e numeração já
	 * existentes quando não alterados.
	 *
	 * @param settings configuração a gravar
	 * @return configuração persistida
	 */
	@Override
	@Transactional
	public FiscalSettings save(FiscalSettings settings) {
		FiscalSettingsEntity entity = currentOrNew();
		entity.setAutomaticEmission(settings.automaticEmission());
		entity.setEnvironment(settings.environment().name());
		entity.setInvoiceSeries(settings.invoiceSeries());
		entity.setNextInvoiceNumber(settings.nextInvoiceNumber());
		entity.setDefaultNcm(settings.defaultNcm());
		entity.setOperationNature(settings.operationNature());
		entity.setAdditionalInfo(settings.additionalInfo());
		return toDomain(repository.save(entity));
	}

	/**
	 * Criptografa e grava o certificado A1, a senha, o titular e a validade.
	 *
	 * @param certificate certificado e senha
	 * @param info        dados extraídos do certificado
	 * @return configuração atualizada
	 */
	@Override
	@Transactional
	public FiscalSettings saveCertificate(FiscalCertificate certificate, FiscalCertificateInfo info) {
		FiscalSettingsEntity entity = currentOrNew();
		entity.setCertificatePfxEncrypted(
				encryptionUtility.encrypt(Base64.getEncoder().encodeToString(certificate.getPfxContent())));
		entity.setCertificatePasswordEncrypted(encryptionUtility.encrypt(certificate.getPassword()));
		entity.setCertificateHolder(info.holder());
		entity.setCertificateExpiresAt(info.expiresAt());
		return toDomain(repository.save(entity));
	}

	/**
	 * Descriptografa o certificado A1 para uso em memória.
	 *
	 * @return certificado ou vazio quando ausente/ilegível
	 */
	@Override
	public Optional<FiscalCertificate> findCertificate() {
		return repository.findFirstByOrderByUpdatedAtDesc().flatMap(entity -> {
			if (entity.getCertificatePfxEncrypted() == null || entity.getCertificatePasswordEncrypted() == null) {
				return Optional.empty();
			}
			String pfxBase64 = encryptionUtility.decrypt(entity.getCertificatePfxEncrypted());
			String password = encryptionUtility.decrypt(entity.getCertificatePasswordEncrypted());
			if (pfxBase64 == null || password == null) {
				LOGGER.error("Não foi possível descriptografar o certificado fiscal. Verifique a ENCRYPTION_KEY.");
				return Optional.empty();
			}
			return Optional.of(new FiscalCertificate(Base64.getDecoder().decode(pfxBase64), password));
		});
	}

	/**
	 * Reserva o próximo número em transação própria, com bloqueio de linha, para
	 * que duas emissões simultâneas nunca recebam o mesmo número.
	 *
	 * @return número reservado
	 */
	@Override
	@Transactional(propagation = Propagation.REQUIRES_NEW)
	public long reserveNextInvoiceNumber() {
		FiscalSettingsEntity entity = repository.findCurrentForUpdate()
				.orElseGet(() -> repository.save(new FiscalSettingsEntity()));
		long reserved = Math.max(1L, entity.getNextInvoiceNumber());
		entity.setNextInvoiceNumber(reserved + 1);
		repository.save(entity);
		return reserved;
	}

	/**
	 * Devolve a entidade vigente ou uma nova.
	 *
	 * @return entidade gerenciada ou nova
	 */
	private FiscalSettingsEntity currentOrNew() {
		return repository.findFirstByOrderByUpdatedAtDesc().orElseGet(FiscalSettingsEntity::new);
	}

	/**
	 * Converte a entidade para o modelo de domínio (sem expor o certificado).
	 *
	 * @param entity entidade persistida
	 * @return configuração de domínio
	 */
	private FiscalSettings toDomain(FiscalSettingsEntity entity) {
		// O emitente vem do cadastro único da empresa; a configuração fiscal guarda
		// apenas o que é exclusivo da nota.
		CompanyProfile company = companyProfileGateway.findCurrent().orElseGet(CompanyProfile::empty);
		CompanyAddress companyAddress = company.safeAddress();
		InvoiceAddress address = new InvoiceAddress(companyAddress.street(), companyAddress.streetNumber(),
				companyAddress.complement(), companyAddress.district(), companyAddress.cityName(),
				companyAddress.cityIbgeCode(), companyAddress.stateCode(), companyAddress.zipCode());
		boolean certificateConfigured = entity.getCertificatePfxEncrypted() != null
				&& entity.getCertificatePasswordEncrypted() != null;
		return new FiscalSettings(entity.getSettingsId(), entity.isAutomaticEmission(),
				FiscalEnvironment.valueOf(entity.getEnvironment()), entity.getInvoiceSeries(),
				entity.getNextInvoiceNumber(), company.legalName(), company.tradeName(), company.companyDocument(),
				company.stateRegistration(), address, company.phone(), entity.getDefaultNcm(),
				entity.getOperationNature(), entity.getAdditionalInfo(), certificateConfigured,
				entity.getCertificateHolder(), entity.getCertificateExpiresAt(), entity.getUpdatedAt());
	}
}

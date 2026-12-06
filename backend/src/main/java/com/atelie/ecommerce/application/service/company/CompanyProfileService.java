package com.atelie.ecommerce.application.service.company;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.audit.AuditService;
import com.atelie.ecommerce.domain.audit.model.AuditAction;
import com.atelie.ecommerce.domain.audit.model.AuditResource;
import com.atelie.ecommerce.domain.common.validation.BrazilianDocuments;
import com.atelie.ecommerce.domain.company.gateway.CompanyProfileGateway;
import com.atelie.ecommerce.domain.company.model.CompanyAddress;
import com.atelie.ecommerce.domain.company.model.CompanyProfile;
import com.atelie.ecommerce.domain.company.model.CompanyProfileValidator;
import com.atelie.ecommerce.domain.exception.BusinessException;
import com.atelie.ecommerce.domain.fiscal.gateway.CityCodeLookup;

/**
 * Casos de uso do cadastro único da empresa: consultar, salvar e fornecer os
 * dados aos demais módulos (frete, nota fiscal, e-mails, loja).
 */
@Service
public class CompanyProfileService {

	private static final Logger LOGGER = LoggerFactory.getLogger(CompanyProfileService.class);

	/** Campos do remetente que pertencem ao cadastro da empresa (e não ao registro de envio). */
	public static final Set<String> SENDER_COMPANY_KEYS = Set.of("name", "email", "phone", "document",
			"company_document", "state_register", "cep", "address", "number", "complement", "district", "city",
			"state");

	private final CompanyProfileGateway profileGateway;
	private final CityCodeLookup cityCodeLookup;
	private final AuditService auditService;

	/**
	 * Cria o serviço.
	 *
	 * @param profileGateway porta do cadastro
	 * @param cityCodeLookup consulta do código IBGE pelo CEP
	 * @param auditService   auditoria
	 */
	public CompanyProfileService(CompanyProfileGateway profileGateway, CityCodeLookup cityCodeLookup,
			AuditService auditService) {
		this.profileGateway = profileGateway;
		this.cityCodeLookup = cityCodeLookup;
		this.auditService = auditService;
	}

	/**
	 * Devolve o cadastro atual (vazio quando ainda não preenchido). Nunca lança
	 * exceção: falha de leitura devolve o cadastro vazio para não derrubar quem
	 * apenas exibe dados (e-mails, loja).
	 *
	 * @return cadastro
	 */
	public CompanyProfile current() {
		try {
			return profileGateway.findCurrent().orElseGet(CompanyProfile::empty);
		} catch (RuntimeException exception) {
			LOGGER.error("Não foi possível ler o cadastro da empresa.", exception);
			return CompanyProfile.empty();
		}
	}

	/**
	 * Normaliza, valida e salva o cadastro.
	 *
	 * @param requested cadastro informado pelo admin
	 * @param principal admin
	 * @return cadastro salvo
	 */
	public CompanyProfile update(CompanyProfile requested, UserPrincipal principal) {
		CompanyProfile normalized = normalize(requested);
		List<String> problems = CompanyProfileValidator.validate(normalized);
		if (!problems.isEmpty()) {
			throw new BusinessException(String.join(" ", problems));
		}
		CompanyProfile saved = profileGateway.save(normalized);
		auditService.log(AuditAction.UPDATE, AuditResource.CONFIG, "company-profile",
				"Dados da empresa atualizados: " + saved.displayName(), principal);
		return saved;
	}

	/**
	 * Monta os dados do remetente do frete a partir do cadastro da empresa. Os
	 * dados exclusivos do frete (modelo de envio, chaves) vêm do registro de
	 * envio; campos da empresa vazios mantêm o valor antigo do registro, para
	 * instalações que ainda não preencheram o cadastro.
	 *
	 * @param shippingConfig registro de envio (MELHOR_ENVIO_SELLER)
	 * @return mapa no formato esperado pela integração de frete
	 */
	public Map<String, Object> shippingSender(Map<String, Object> shippingConfig) {
		Map<String, Object> sender = new HashMap<>(shippingConfig == null ? Map.of() : shippingConfig);
		CompanyProfile company = current();
		CompanyAddress address = company.safeAddress();
		putIfFilled(sender, "name", firstFilled(company.legalName(), company.tradeName()));
		putIfFilled(sender, "email", company.contactEmail());
		putIfFilled(sender, "phone", company.phone());
		putIfFilled(sender, "document", company.ownerDocument());
		putIfFilled(sender, "company_document", company.companyDocument());
		putIfFilled(sender, "state_register", company.stateRegistration());
		putIfFilled(sender, "cep", address.zipCode());
		putIfFilled(sender, "address", address.street());
		putIfFilled(sender, "number", address.streetNumber());
		putIfFilled(sender, "complement", address.complement());
		putIfFilled(sender, "district", address.district());
		putIfFilled(sender, "city", address.cityName());
		putIfFilled(sender, "state", address.stateCode());
		if (filled(company.companyDocument()) && !filled(company.stateRegistration())) {
			sender.put("state_register", "ISENTO");
		}
		return sender;
	}

	/**
	 * Aplica ao cadastro da empresa os dados de remetente enviados pela tela
	 * antiga de frete (compatibilidade). Somente campos preenchidos alteram o
	 * cadastro.
	 *
	 * @param sender    dados no formato do remetente do frete
	 * @param principal admin
	 * @return cadastro atualizado (ou o atual, se nada mudou)
	 */
	public CompanyProfile applySenderFields(Map<String, Object> sender, UserPrincipal principal) {
		CompanyProfile current = current();
		boolean hasCompanyData = SENDER_COMPANY_KEYS.stream().anyMatch(fieldKey -> filled(text(sender, fieldKey)));
		if (!hasCompanyData) {
			return current;
		}
		CompanyAddress address = current.safeAddress();
		String stateRegistration = text(sender, "state_register");
		if (stateRegistration != null && "ISENTO".equalsIgnoreCase(stateRegistration.trim())) {
			stateRegistration = null;
		}
		CompanyProfile merged = new CompanyProfile(current.id(),
				firstFilled(text(sender, "name"), current.legalName()), current.tradeName(),
				firstFilled(text(sender, "company_document"), current.companyDocument()),
				firstFilled(stateRegistration, current.stateRegistration()),
				firstFilled(text(sender, "document"), current.ownerDocument()),
				new CompanyAddress(firstFilled(text(sender, "address"), address.street()),
						firstFilled(text(sender, "number"), address.streetNumber()),
						firstFilled(text(sender, "complement"), address.complement()),
						firstFilled(text(sender, "district"), address.district()),
						firstFilled(text(sender, "city"), address.cityName()),
						sameZip(text(sender, "cep"), address.zipCode()) ? address.cityIbgeCode() : null,
						firstFilled(text(sender, "state"), address.stateCode()),
						firstFilled(text(sender, "cep"), address.zipCode())),
				firstFilled(text(sender, "email"), current.contactEmail()),
				firstFilled(text(sender, "phone"), current.phone()), current.whatsapp(), current.siteUrl(),
				current.logoUrl(), current.instagramUrl(), current.tiktokUrl(), current.youtubeUrl(),
				current.marketplaceUrl(), current.updatedAt());
		return update(merged, principal);
	}

	/**
	 * Indica se o CEP informado é o mesmo do cadastro (mantém o código IBGE).
	 *
	 * @param informed CEP informado
	 * @param stored   CEP gravado
	 * @return {@code true} quando iguais ou quando nada foi informado
	 */
	private static boolean sameZip(String informed, String stored) {
		return !filled(informed) || BrazilianDocuments.digitsOnly(informed).equals(stored);
	}

	/**
	 * Lê um texto de um mapa.
	 *
	 * @param source   mapa
	 * @param fieldKey chave
	 * @return texto ou nulo
	 */
	private static String text(Map<String, Object> source, String fieldKey) {
		Object value = source == null ? null : source.get(fieldKey);
		return value == null ? null : value.toString();
	}

	/**
	 * Normaliza documentos, telefones, CEP e UF e completa o código IBGE pelo
	 * CEP.
	 *
	 * @param requested cadastro informado
	 * @return cadastro normalizado
	 */
	private CompanyProfile normalize(CompanyProfile requested) {
		CompanyAddress address = requested.safeAddress();
		String zipCode = digitsOrNull(address.zipCode());
		String ibgeCode = digitsOrNull(address.cityIbgeCode());
		if (ibgeCode == null && zipCode != null && zipCode.length() == 8) {
			ibgeCode = lookupIbge(zipCode).orElse(null);
		}
		String stateCode = trimToNull(address.stateCode());
		CompanyAddress normalizedAddress = new CompanyAddress(trimToNull(address.street()),
				trimToNull(address.streetNumber()), trimToNull(address.complement()), trimToNull(address.district()),
				trimToNull(address.cityName()), ibgeCode,
				stateCode == null ? null : stateCode.toUpperCase(Locale.ROOT), zipCode);
		String email = trimToNull(requested.contactEmail());
		return new CompanyProfile(requested.id(), trimToNull(requested.legalName()), trimToNull(requested.tradeName()),
				digitsOrNull(requested.companyDocument()), digitsOrNull(requested.stateRegistration()),
				digitsOrNull(requested.ownerDocument()), normalizedAddress,
				email == null ? null : email.toLowerCase(Locale.ROOT), digitsOrNull(requested.phone()),
				digitsOrNull(requested.whatsapp()), trimToNull(requested.siteUrl()), trimToNull(requested.logoUrl()),
				trimToNull(requested.instagramUrl()), trimToNull(requested.tiktokUrl()),
				trimToNull(requested.youtubeUrl()), trimToNull(requested.marketplaceUrl()), requested.updatedAt());
	}

	/**
	 * Consulta o código IBGE sem deixar a falha do serviço externo impedir o
	 * salvamento.
	 *
	 * @param zipCode CEP
	 * @return código IBGE, se encontrado
	 */
	private Optional<String> lookupIbge(String zipCode) {
		try {
			return cityCodeLookup.findIbgeCodeByZipCode(zipCode);
		} catch (RuntimeException exception) {
			LOGGER.warn("Consulta do código IBGE falhou para o CEP {}: {}", zipCode, exception.getMessage());
			return Optional.empty();
		}
	}

	/**
	 * Grava o valor no mapa quando preenchido.
	 *
	 * @param target   mapa
	 * @param fieldKey chave
	 * @param value    valor
	 */
	private static void putIfFilled(Map<String, Object> target, String fieldKey, String value) {
		if (filled(value)) {
			target.put(fieldKey, value);
		}
	}

	/**
	 * Devolve o primeiro valor preenchido.
	 *
	 * @param first    primeiro
	 * @param fallback alternativa
	 * @return valor preenchido ou nulo
	 */
	private static String firstFilled(String first, String fallback) {
		return filled(first) ? first : fallback;
	}

	/**
	 * Indica texto preenchido.
	 *
	 * @param value texto
	 * @return {@code true} quando não vazio
	 */
	private static boolean filled(String value) {
		return value != null && !value.isBlank();
	}

	/**
	 * Mantém só dígitos; vazio vira nulo.
	 *
	 * @param value texto
	 * @return dígitos ou nulo
	 */
	private static String digitsOrNull(String value) {
		String digits = BrazilianDocuments.digitsOnly(value);
		return digits.isEmpty() ? null : digits;
	}

	/**
	 * Remove espaços; vazio vira nulo.
	 *
	 * @param value texto
	 * @return texto ou nulo
	 */
	private static String trimToNull(String value) {
		if (value == null) {
			return null;
		}
		String trimmed = value.trim();
		return trimmed.isEmpty() ? null : trimmed;
	}
}

package com.atelie.ecommerce.application.service.company;

import org.springframework.stereotype.Service;

/**
 * Fornece a identidade pública da loja (nome, contato, redes) a partir do
 * cadastro único da empresa.
 */
@Service
public class BrandIdentityService {

	private final CompanyProfileService companyProfileService;

	/**
	 * Cria o serviço.
	 *
	 * @param companyProfileService cadastro da empresa
	 */
	public BrandIdentityService(CompanyProfileService companyProfileService) {
		this.companyProfileService = companyProfileService;
	}

	/**
	 * Identidade atual. Nunca lança exceção: sem cadastro, usa os padrões.
	 *
	 * @return identidade da loja
	 */
	public BrandIdentity current() {
		return BrandIdentity.from(companyProfileService.current());
	}

	/**
	 * Identidade atual, aceitando serviço ausente (testes e componentes opcionais).
	 *
	 * @param service serviço (pode ser nulo)
	 * @return identidade atual ou padrão
	 */
	public static BrandIdentity currentOrDefault(BrandIdentityService service) {
		return service == null ? BrandIdentity.defaults() : service.current();
	}
}

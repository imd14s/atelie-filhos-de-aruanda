package com.atelie.ecommerce.infrastructure.fiscal.cep;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import com.atelie.ecommerce.domain.fiscal.gateway.CityCodeLookup;
import com.atelie.ecommerce.domain.fiscal.model.FiscalDataValidator;

/**
 * Busca o código IBGE do município pelo CEP no serviço público ViaCEP (o mesmo
 * já usado no checkout da loja). Resultados são guardados em memória.
 */
@Component
public class ViaCepCityCodeLookup implements CityCodeLookup {

	private static final Logger LOGGER = LoggerFactory.getLogger(ViaCepCityCodeLookup.class);
	private static final String VIACEP_URL = "https://viacep.com.br/ws/{zipCode}/json/";

	private final RestTemplate restTemplate;
	private final Map<String, String> cache = new ConcurrentHashMap<>();

	/**
	 * Cria o adaptador.
	 *
	 * @param restTemplate cliente HTTP compartilhado
	 */
	public ViaCepCityCodeLookup(RestTemplate restTemplate) {
		this.restTemplate = restTemplate;
	}

	/**
	 * Busca o código IBGE do município do CEP.
	 *
	 * @param zipCode CEP (com ou sem máscara)
	 * @return código IBGE com 7 dígitos, ou vazio
	 */
	@Override
	@SuppressWarnings("unchecked")
	public Optional<String> findIbgeCodeByZipCode(String zipCode) {
		String digits = FiscalDataValidator.digitsOnly(zipCode);
		if (digits.length() != 8) {
			return Optional.empty();
		}
		String cached = cache.get(digits);
		if (cached != null) {
			return Optional.of(cached);
		}
		try {
			Map<String, Object> response = restTemplate.getForObject(VIACEP_URL, Map.class, digits);
			Object ibge = response == null ? null : response.get("ibge");
			String ibgeCode = ibge == null ? "" : FiscalDataValidator.digitsOnly(ibge.toString());
			if (ibgeCode.length() == 7) {
				cache.put(digits, ibgeCode);
				return Optional.of(ibgeCode);
			}
		} catch (RestClientException exception) {
			LOGGER.warn("Não foi possível consultar o ViaCEP para o CEP informado: {}", exception.getMessage());
		}
		return Optional.empty();
	}
}

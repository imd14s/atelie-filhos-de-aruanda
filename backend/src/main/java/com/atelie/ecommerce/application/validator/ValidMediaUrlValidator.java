package com.atelie.ecommerce.application.validator;

import java.net.MalformedURLException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.atelie.ecommerce.application.service.company.BrandIdentityService;

/**
 * Aceita apenas links de mídia hospedados em serviços conhecidos (Cloudinary,
 * avatar do Google, armazenamento local) ou no site cadastrado na empresa e
 * seus subdomínios. Nenhum domínio da loja fica fixo no código.
 */
@Component
public class ValidMediaUrlValidator implements ConstraintValidator<ValidMediaUrl, String> {

	private static final Set<String> FIXED_ALLOWED_HOSTS = Set.of("res.cloudinary.com", "lh3.googleusercontent.com",
			"localhost", "minio");

	private static final String GOOGLE_AVATAR_DOMAIN = "lh3.googleusercontent.com";
	private static final String WWW_PREFIX = "www.";

	private BrandIdentityService brandIdentityService;
	private String storageBaseUrl;

	/**
	 * Recebe a identidade da loja (site cadastrado na empresa). Opcional.
	 *
	 * @param brandIdentityService identidade da loja
	 */
	@Autowired(required = false)
	public void setBrandIdentityService(BrandIdentityService brandIdentityService) {
		this.brandIdentityService = brandIdentityService;
	}

	/**
	 * Recebe o endereço público do armazenamento de mídia. Opcional.
	 *
	 * @param storageBaseUrl endereço base das mídias enviadas
	 */
	@Value("${app.storage.local.base-url:}")
	public void setStorageBaseUrl(String storageBaseUrl) {
		this.storageBaseUrl = storageBaseUrl;
	}

	/**
	 * Valida o link de mídia.
	 *
	 * @param mediaUrl link informado (vazio é aceito; obrigatoriedade é de outra regra)
	 * @param context  contexto da validação
	 * @return true quando o link é http(s) e o host é permitido
	 */
	@Override
	public boolean isValid(String mediaUrl, ConstraintValidatorContext context) {
		if (mediaUrl == null || mediaUrl.isBlank()) {
			return true;
		}

		String trimmedUrl = mediaUrl.trim();

		if (!trimmedUrl.startsWith("http://") && !trimmedUrl.startsWith("https://")) {
			return false;
		}

		try {
			String host = new URL(trimmedUrl).getHost().toLowerCase(Locale.ROOT);

			if (!isAllowedHost(host)) {
				return false;
			}

			return !host.equals(GOOGLE_AVATAR_DOMAIN) || isGoogleAvatarUrl(trimmedUrl);
		} catch (MalformedURLException exception) {
			return false;
		}
	}

	/**
	 * Host permitido: serviços fixos, host do armazenamento ou o domínio do site
	 * cadastrado (e seus subdomínios).
	 *
	 * @param host host do link, em minúsculas
	 * @return true quando permitido
	 */
	private boolean isAllowedHost(String host) {
		if (FIXED_ALLOWED_HOSTS.contains(host)) {
			return true;
		}
		for (String allowedDomain : configuredDomains()) {
			if (host.equals(allowedDomain) || host.endsWith("." + allowedDomain)) {
				return true;
			}
		}
		return false;
	}

	/**
	 * Domínios vindos da configuração: armazenamento de mídia e site da empresa.
	 *
	 * @return domínios sem "www."
	 */
	private Set<String> configuredDomains() {
		Set<String> domains = new HashSet<>();
		addHost(domains, storageBaseUrl);
		if (brandIdentityService != null) {
			addHost(domains, brandIdentityService.current().siteUrl());
		}
		return domains;
	}

	/**
	 * Extrai o host de um endereço e o adiciona ao conjunto, sem "www.".
	 *
	 * @param domains conjunto de domínios
	 * @param address endereço (pode ser nulo ou inválido: é ignorado)
	 */
	private static void addHost(Set<String> domains, String address) {
		if (address == null || address.isBlank()) {
			return;
		}
		try {
			String host = new URI(address.trim()).getHost();
			if (host == null || host.isBlank()) {
				return;
			}
			String normalized = host.toLowerCase(Locale.ROOT);
			domains.add(normalized.startsWith(WWW_PREFIX) ? normalized.substring(WWW_PREFIX.length()) : normalized);
		} catch (URISyntaxException exception) {
			// Endereço mal configurado: não libera nenhum domínio.
		}
	}

	/**
	 * Confere se o link do Google é de avatar.
	 *
	 * @param mediaUrl link
	 * @return true para links de avatar/foto
	 */
	private boolean isGoogleAvatarUrl(String mediaUrl) {
		return mediaUrl.toLowerCase().contains("/a/") || mediaUrl.toLowerCase().contains("/photo");
	}
}
